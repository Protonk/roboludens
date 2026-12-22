(in-ns 'home)
;; No clock or phase in the reader. One timed receipt per character.
;; A letter arriving after A is the teaching signal for its stored features.
;; No teacher-supplied occurrence labels. The alphabet and two alternatives
;; are given. A zero forecast counts as an abstention, not a correct answer.
(defn stream [motif phase n]
  (take n (drop phase (cycle (map str motif)))))
(defn attend [player arrivals a b c timing train?]
  (loop [p player pending nil rows [] xs arrivals]
    (if-let [item (first xs)]
      (let [target (when pending (cond (= item b) 1 (= item c) -1 :else (throw (ex-info "bad successor" {}))))
            learned (if (and target train?) (r/learn p pending target) p)
            heard (r/hear learned item)
            x (when (= item a) (r/features (if (= timing :before) learned heard)))
            vote (when x (fit/predict (:readout learned) x))]
        (recur heard x (conj rows {:arrival (count rows) :letter item
                                   :before (:fast p) :after (:fast heard)
                                   :settle target :train? train? :prediction vote})
               (next xs)))
      {:player p :pending pending :rows rows})))
(defn hits [events]
  (for [[prev now] (partition 2 1 events) :when (:settle now)]
    (= (:prediction prev) (:settle now))))
(defn course [a b c timing]
  (let [motif (str a b a c)
        run #(attend %1 %2 a b c timing %3)
        lesson (run (r/reader) (stream motif 0 16) true)
        born (assoc (r/reader) :readout (:readout (:player lesson)))
        ;; Each newcomer inherits the same fit but no fast or slow context.
        trials (mapv #(run born (stream motif % 12) false) (range 4))
        scores (mapv #(mapv bool-int (hits (:rows %))) trials)]
    {:motif motif :timing timing :lesson lesson :born born :trials trials :scores scores}))
(def evening
  (vec (for [alphabet [["A" "B" "C"] ["a" "b" "c"]]
             [a b c] (for [x alphabet y alphabet z alphabet
                           :when (= 3 (count (set [x y z])))] [x y z])
             timing [:before :after]]
         (course a b c timing))))
(record! "births" evening)
(show :birth (mapv #(select-keys % [:motif :timing :scores]) (take 2 evening)))
(show :alphabet (mapv (fn [x] [(:motif x) (:timing x) (reduce + (mapcat rest (:scores x)))]) evening))

;; Test interventions from the same newly born state. Constrain the
;; inherited bit to two physically reachable byte states after B and C.
(defn orphan [prior phase]
  (let [l (first evening)
        fresh (:born l)
        child (if prior (r/hear fresh prior) fresh)
        row (attend child (stream "ABAC" phase 8) "A" "B" "C" :before false)]
    {:prior prior :first-phase phase :pre? true :answers (vec (hits (:rows row)))
     :arrivals (:rows row)}))
(def orphans (vec (for [i [0 2] prev [nil "B" "C"]] (orphan prev i))))
(show :priors (mapv #(select-keys % [:first-phase :prior :answers]) (record! "priors" orphans)))

;; Let a trained elder hear the eight characters behind each co-birth.
;; The newcomer has the same training. Only the optional pulse carries phase.
(defn join-at [phase signal]
  (let [fresh (:born (first evening))
        history (stream "ABAC" phase 8)
        elder (reduce r/hear fresh history)
        phone (case signal :mute nil :same (bit-test (:fast elder) 0)
                    :other (not (bit-test (:fast elder) 0)))
        youth (if (nil? phone) fresh (assoc fresh :fast (bool-int phone)))
        together (stream "ABAC" phase 8)
        read-both #(attend % together "A" "B" "C" :before false)
        [a b] (mapv read-both [elder youth])
        guess #(mapv :prediction (filter :prediction (:rows %)))]
    (assert (= (rest (guess a)) (rest (guess b))))
    (assert (= (:player a) (:player b)))
    {:elder-only (mapv vector (range -8 0) history) :pulse phone :before 0
     :channel signal :elder (guess a) :new (guess b)
     :elder-log (:rows a) :new-log (:rows b)}))
(def meetings (vec (for [p [0 2] mode [:mute :same :other]] (join-at p mode))))
(show :meetings (mapv (fn [m] [(:channel m) (:elder m) (:new m)])
                      (record! "meetings" meetings)))
(assert (= [false true false true true false] (mapv #(= (:elder %) (:new %)) meetings)))
;; A genuinely untrained pair can also acquire its own fits 2 arrivals apart.
(def from-scratch
  (mapv (fn [phase] (attend (r/reader) (stream "ABAC" phase (- 32 phase))
                            "A" "B" "C" :before true)) [0 2]))
(record! "from-scratch" from-scratch)
(show :from-scratch (mapv #(mapv :prediction (filter :prediction (:rows %))) from-scratch))
(assert (every? true? (mapcat #(take-last 8 (hits (:rows %))) from-scratch)))

;; Cheap competition. The association between one local vote and a successor
;; is supplied by adjacent arrivals, not by the episode number. A public fork
;; and binary alphabet are paid for in the wiring. No ability to unlearn a
;; selected receipt. The simple setting is deliberately fallible after a shock.
(defn train-wire [items fork positive timing bit]
  (loop [fast 0 prev nil link nil events [] items items]
    (if-let [s (first items)]
      (let [f (cells/tick fast (int (first s)))
            now (if (= timing :before) fast f)
            learned (if prev (* prev (r/sign (= s positive))) link)]
        (recur f (when (= s fork) (cells/vote now bit)) learned
               (conj events {:arrival (count events) :item s :previous-vote prev :link learned}) (next items)))
      {:bit bit :link link :timing timing :events events})))
(defn continue-wire [{:keys [bit link timing]} fork yes no successors cue n]
  (loop [fast 0 s cue uttered []]
    (let [f (cells/tick fast (int (first s)))
          context (if (= timing :before) fast f)
          next-s (if (= s fork) (if (= link (cells/vote context bit)) yes no) (successors s))
          output (conj uttered s)]
      (if (or (= n (count output)) (nil? next-s)) output
          (recur f next-s output)))))
(defn wires [motif fork yes no bit cues paths]
  ;; Inspect observed unambiguous edges once. Terminal edges across cuts
  ;; belong to this continuous stream too. Stop externally, after four words.
  (let [xs (vec (stream motif 0 (inc (* 4 (count motif)))))
        plain (remove #(= fork (first %)) (partition 2 1 xs))
        route (into {} (map vec plain))]
    (assert (every? (fn [[x y]] (= (route x) y)) plain))
    (mapv (fn [timing]
            (let [training (train-wire xs fork yes timing bit)
                  say #(apply str (continue-wire (dissoc training :events) fork yes no route % 4))
                  result (mapv say cues)]
              (assert (= (= timing :before) (= paths result)))
              {:mode timing :cues cues :plain route :training training :said result}))
          [:before :after])))
(def cheaper (concat (wires "ADBEFDBC" "B" "E" "C" 2 ["A" "F"] ["ADBE" "FDBC"])
                     (wires "ABAC" "A" "B" "C" 0 ["C" "B"] ["CABA" "BACA"])))
(show :spoken (mapv :said (record! "spoken" (vec cheaper))))
