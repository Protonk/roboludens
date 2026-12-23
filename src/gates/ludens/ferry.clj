(ns ludens.ferry
  "Two crossings, one consultation. Only the clerk sees the turned hinges."
  (:require [ludens.agnesi :as a]
            [ludens.clock :as clock]
            [ludens.lending :as lending]
            [ludens.lesson :as lesson]))

;; The pilot sees five signs. The sixth input is the constant +1.
;; A cue is [question switch], counting switches from the right.
(def cues (vec (for [q (range 8) b (range 4)] [q b])))

(defn- sign-bit [n i] (if (bit-test n i) -1 1))

(def inputs
  (into {} (for [[q b :as cue] cues]
             [cue (into (pop (lending/questions q))
                        [(sign-bit b 0) (sign-bit b 1) 1])])))

;; A signed literal is a one-input threshold gate. 0 always fires.
;; A gated output drives one signed wire or a constant into the hinge.
(def parts
  (vec (for [gate (range -5 6) wire (range -6 7) :when (not (zero? wire))]
         [gate wire])))

(def codes (zipmap parts (range 1 (inc (count parts)))))

(defn pack [pilot]
  (if (empty? pilot) 0
      (or (codes (first pilot)) (throw (ex-info "Unknown part." {:pilot pilot})))))

(defn unpack [parcel]
  (if (zero? parcel) [] [(parts (dec parcel))]))

(defn letters
  "Default first, then a blank and any other part already on this rack."
  [pilot]
  (vec (distinct (concat [(pack pilot) 0] (map codes pilot)))))

(defn- literal [x i]
  (if (pos? i) (x (dec i)) (- (x (dec (- i))))))

(defn local
  "First gate to fire drives the actuator. A miss leaves the line open."
  [pilot x]
  (some (fn [[gate wire :as part]]
          (when (or (zero? gate) (pos? (literal x gate)))
            {:part part :act (literal x wire)}))
        pilot))

(defn cards
  "Pair cards by text, keeping the instrument separate from the clerk's wind."
  [q4 q8]
  (when-not (and (= :q4 (:reader (lesson/check q4)))
                 (= :q8 (:reader (lesson/check q8)))
                 (= (mapv :instruction (:cards q4)) (mapv :instruction (:cards q8))))
    (throw (ex-info "Need matching Q4 and Q8 decks." {})))
  (mapv (fn [instrument weather]
          (let [answers (:answers (lesson/policy :q8 weather))]
            {:instruction (:instruction instrument)
             :wind (into {} (for [[q b :as cue] cues] [cue (sign-bit (answers q) b)]))
             :line (fn [[q b]]
                     (let [{:keys [bits tokens]} (nth (:receipts instrument) q)]
                       {:bit (sign-bit (Integer/parseInt bits 2) b) :tokens tokens}))}))
        (:cards q4) (:cards q8)))

(defn crossing
  "The gate gets x alone. Only a miss can request the named switch.
   The clerk checks the return after the action is irrevocable."
  [{:keys [wind line fallback] :or {fallback 1}} pilot cue pulse price]
  (let [x (inputs cue)
        move (local pilot x)
        call (when (and (nil? move) (some? price)) (line cue))
        act (or (:act move) (:bit call) fallback)
        away (a/hinge :nearest (* 4 (wind cue)) [pulse 0])
        back (a/hinge :nearest (* 4 act) away)]
    {:cue cue :inputs x :part (:part move) :call call :act act
     :away away :back back :home (= [pulse 0] back)}))

(defn depart
  "Seal the mail before the first cue. With :stay there is no handoff.
   For :lend, :send may name an installed byte or 0 instead of the default.
   A blank envelope and a loan cost the same. :near-only lets the near
   pilot call on a miss and retires any unspent allowance at handoff."
  [world pilot near {:keys [relief price first-call send]
                     :or {relief :stay first-call :ordinary}}]
  (when (and (some? send)
             (not (and (= :lend relief)
                       (or (= 0 send) (some #(= send (codes %)) pilot)))))
    (throw (ex-info "Choose a blank or an installed part before departure." {:send send})))
  (let [parcel (case relief :stay nil :blank 0 :lend (or send (pack pilot)))
        trip (case first-call
               (:ordinary :near-only) (crossing world pilot near 9 price)
               :force (crossing world [] near 9 price)
               :reserve (crossing world pilot near 9 nil))]
    {:instruction (:instruction world) :price price :pilot pilot :first-call first-call
     :parcel parcel :near trip
     :balance (when-not (or (:call trip) (= first-call :near-only)) price)}))

(defn finish
  "Only the parcel (or the resident's circuit), balance and new cue
   reach the far pilot. Neither a page of the clerk's log nor a home bit."
  [world {:keys [pilot parcel near balance price] :as here} far]
  (when-not (= (:instruction world) (:instruction here))
    (throw (ex-info "Choose the same card for both crossings." {})))
  (let [other (if (some? parcel) (unpack parcel) pilot)
        trip (crossing world other far 25 balance)
        call (or (:call near) (:call trip))
        rent (count pilot)
        post (if (some? parcel) 1 0)
        home (and (:home near) (:home trip))
        bill (+ rent post (if call price 0))]
    (assoc here :far trip :home home :rent rent :post post
           :tokens (or (:tokens call) 0)
           :bill bill :net (- (if home 100 0) bill))))

(defn sail [world pilot [near far] terms]
  (finish world (depart world pilot near terms) far))

(defn split
  "Eight cues per card never enter a fitting trial. Rotate by card number."
  [seat]
  (let [held? (fn [[q b]] (= (mod q 4) (mod (+ seat b) 4)))]
    {:fit (filterv (complement held?) cues) :exam (filterv held? cues)}))

(defn pairs [xs] (for [x xs y xs] [x y]))

(def prices [2 16 40 nil])

(defn agenda
  "Rank every part once per 132 slots. Every twelfth slot removes a part
   instead of trying its ranked attachment. The second ranking stops early.
   Supply a different vector of offers to change this schedule."
  ([] (agenda @clock/strip))
  ([^String tape]
   (let [n (count parts)
         order (fn [round]
                 (let [rank (fn [i]
                              (let [start (* 32 (+ i (* n round)))]
                                (subs tape start (+ 32 start))))]
                   (sort-by rank (range n))))]
     (mapv (fn [i p]
             {:price (prices (quot i 48))
              :shift (mod (+ 1 (* i 7)) 24)
              :phase (mod (quot i 2) 2)
              :op (case (mod i 12) 11 :prune (1 4 7 10) :tail :head)
              :part (parts p)})
           (range 192) (mapcat order (range 2))))))

(defn propose
  "One attachment or removal. A full rack loses its last part."
  [pilot {:keys [op part]}]
  (case op
    :prune (if (seq pilot) (pop pilot) [])
    :head (vec (take 3 (cons part pilot)))
    :tail (conj (vec (take 2 pilot)) part)))

(defn supplies
  "Each cue appears exactly once per bank per trial. Alternate relief
   changes phase so that neither bank always gets the same relief cues."
  [fit school {:keys [shift phase price]} i]
  (let [relieve? (case school :private false :lend (even? (+ phase i)) :always true)]
    [[(fit i) (fit (mod (+ shift i) (count fit)))]
     {:price price :relief (if relieve? :lend :stay)}]))

(defn flight
  "Reconstruct one numbered flight of either contestant."
  [world fit school offer pilot i]
  (let [[route terms] (supplies fit school offer i)]
    (sail world pilot route terms)))

(defn- trial [world fit school offer pilot]
  (loop [i 0, home 0, near 0, far 0, tokens 0, bill 0]
    (if (= i (count fit))
      {:home home :near near :far far :tokens tokens :bill bill :net (- (* 100 home) bill)}
      (let [r (flight world fit school offer pilot i)]
        (recur (inc i) (if (:home r) (inc home) home)
               (if (:call (:near r)) (inc near) near)
               (if (:call (:far r)) (inc far) far)
               (+ tokens (long (:tokens r))) (+ bill (long (:bill r))))))))

(defn step
  "Pay for building the challenger even if it loses. Only the comparison of
   whole-trip receipts selects a circuit. No per-bank reward or Qwen target."
  [world fit school pilot offer]
  (let [candidate (propose pilot offer)
        fee (if (= :prune (:op offer)) 0 8)
        a (trial world fit school offer pilot)
        b (trial world fit school offer candidate)
        won (> (- (:net b) fee) (:net a))]
    {:pilot pilot :candidate candidate :offer offer :fee fee
     :incumbent a :challenger b :accepted won
     :end (if won candidate pilot)}))

(defn educate
  "The clerk keeps both trials. Only :end carries over to the next offer."
  [world seat school offers start]
  (let [fit (:fit (split seat))]
    (reduce (fn [{:keys [end log]} offer]
              (let [r (step world fit school end offer)]
                {:end (:end r) :log (conj log r)}))
            {:end start :log []} offers)))

(defn position [run after]
  (if (zero? after) (or (get-in run [:log 0 :pilot]) (:end run))
      (:end (nth (:log run) (dec after)))))
