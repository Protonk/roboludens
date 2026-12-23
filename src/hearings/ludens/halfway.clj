(ns ludens.halfway
  "One objection buys one hearing. The tape has no turn of its own."
  (:require [ludens.clock :as clock]
            [ludens.reader :as r]))

(def lines {\H "Hold my place." \T "Take my hand."})

;; A vote encodes the complete reader at a rest. The cue at the end
;; of every hearing restores fast 120 and there are no fitted loans.
(defn reader [yes] (r/reader 120 (r/sign yes)))

(defn hearing [person card timing pulse]
  (let [line (lines card)
        at-period (r/hear person line)
        [at-space arrivals]
        (case timing
          :before [(r/hear (r/observe at-period pulse) " ")
                   [[:hear line] [:observe pulse] [:hear " "]]]
          :after [(r/observe (r/hear at-period " ") pulse)
                  [[:hear line] [:hear " "] [:observe pulse]]])
        [end reply] (r/listen at-space "my" :offer)]
    {:reader end :reply reply :arrivals (conj arrivals [:offer "my"])}))

;; The same eight hearings occur throughout a run. Tabulate the actual
;; neurons. Neither the tape address nor the other readers go to them.
(def ^:private hearings
  (into {}
        (for [vote [false true] card [\H \T] when-pulsed [:before :after]
              :let [result (hearing (reader vote) card when-pulsed (not vote))
                    yes (get-in result [:reply :yes])]]
          (do (assert (= (reader yes) (:reader result)))
              [[vote card when-pulsed] (dissoc result :reader)]))))

(defn tape [here] (or (:tape here) @clock/strip))

(defn ring
  "Connection i delivers the vote of i-1 to i, reversed if crossed.
   Four bits give the outgoing settings for H/no, H/yes, T/no, T/yes,
   low bit first. A set bit turns the outgoing plug over."
  ([votes crossed rule] (ring votes crossed rule {}))
  ([votes crossed rule opts]
   (let [here (merge {:caller :ends :timing :after :phase 0 :tape nil :chair 0}
                     opts {:votes votes :crossed crossed :rule rule})
         {:keys [caller timing phase chair]} here]
     (when-not (and (every? #{:caller :timing :phase :tape :chair} (keys opts))
                    (every? vector? [votes crossed]) (<= 2 (count votes))
                    (= (count votes) (count crossed)) (every? boolean? (into votes crossed))
                    (or (= rule :coupled) (and (nat-int? rule) (< rule 16)))
                    (or (#{:before :after} timing)
                        (and (vector? timing) (= (count timing) (count votes))
                             (every? #{:before :after} timing)))
                    (#{:ends :round} caller)
                    (or (nil? (:tape here))
                        (and (string? (:tape here)) (re-matches #"[HT]+" (:tape here))))
                    (nat-int? phase) (< phase (count (tape here)))
                    (nat-int? chair) (< chair (count votes)))
       (throw (ex-info "Check votes, wires, clock and rule." {:position here})))
     here)))

(defn message [{:keys [votes crossed]} i]
  (not= (votes (mod (dec i) (count votes))) (crossed i)))

(defn objections [{:keys [votes] :as here}]
  (filterv #(not= (votes %) (message here %)) (range (count votes))))

(defn page [here]
  (let [open (set (objections here))]
    (apply str (map #(if (open %) \! \.) (range (count (:votes here)))))))

(defn- call-on [{:keys [caller chair votes]} open card]
  (case caller
    :ends (if (= card \H) (first open) (peek open))
    :round (apply min-key #(mod (- chair %) (count votes)) open)))

(defn step
  "Return [position receipt], or nil at rest. The rule is fixed before
   play. Only :coupled lets the incoming plug drive the outgoing one."
  [{:keys [votes crossed phase rule timing caller chair] :as here}]
  (let [open (objections here)]
    (when (seq open)
      (let [strip (tape here)
            card (nth strip phase)
            i (call-on here open card)
            j (mod (inc i) (count votes))
            old (votes i)
            row (+ (if (= card \H) 0 2) (if old 1 0))
            order (when (integer? rule) (bit-test rule row))
            pulse (message here i)
            at (if (vector? timing) (timing i) timing)
            {:keys [reply arrivals]} (hearings [old card at])
            new (:yes reply)
            ;; Settle this objection. If the reader stands by its vote,
            ;; the incoming plug must turn. Nothing here protects the next one.
            in? (not= new pulse)
            out? (if (= rule :coupled) in? order)
            wires (cond-> crossed in? (update i not) out? (update j not))
            there (cond-> (assoc here :votes (assoc votes i new) :crossed wires
                                 :phase (mod (inc phase) (count strip)))
                    (= caller :round) (assoc :chair (mod (dec chair) (count votes))))]
        [there {:phase phase :at i :card card :old old :order order
                :arrivals arrivals :reply reply :input-turned in? :output-turned out?}]))))

(defn play
  "Keep at most limit hearings. A receipt's vector index is its move number."
  [here limit]
  (when-not (nat-int? limit) (throw (ex-info "Count whole hearings." {:limit limit})))
  (loop [pos here log []]
    (if-let [[after receipt] (and (< (count log) limit) (step pos))]
      (recur after (conj log receipt))
      {:start here :log log :end pos :stopped (empty? (objections pos))})))

(defn replay [{:keys [start log end stopped]}]
  (let [ps (reductions (fn [pos event]
                         (let [[after actual] (step pos)]
                           (when-not (and after (= actual event))
                             (throw (ex-info "The hearing differs." {:event event})))
                           after))
                       start log)
        history (vec ps)]
    (when-not (and (= end (peek history)) (= stopped (empty? (objections end))))
      (throw (ex-info "Check the last position." {})))
    history))

(defn turn [here i] (update-in here [:crossed i] not))

(defn- timings [{:keys [votes timing]}]
  (if (vector? timing) timing (vec (repeat (count votes) timing))))

(defn join
  "Cut immediately before reader 0 on each ring. Splice the leads,
   leaving plugs with their recipients. Use one shared clock thereafter."
  [a b]
  (when-not (= (dissoc a :crossed :votes :timing) (dissoc b :crossed :votes :timing))
    (throw (ex-info "Choose the common clock and equipment explicitly." {})))
  (cond-> (-> a (update :votes into (:votes b)) (update :crossed into (:crossed b)))
    (or (vector? (:timing a)) (not= (:timing a) (:timing b)))
    (assoc :timing (into (timings a) (timings b)))))
