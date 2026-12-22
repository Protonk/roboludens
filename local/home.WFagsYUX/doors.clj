(in-ns 'home)

;; The keeper has to put a load somewhere before it can be retrieved.
;; N equally spaced approaches. The flying reader has no world argument.
;; Clocks 0 deposit, 1..N-1 survey, N test approach, N+1 return, N+2 lesson.
(defn deposit [n port]
  (assert (<= 0 port (dec n)))
  {:ports n :accept port :trim 0 :wind 0})
(defn landing [{:keys [ports accept trim wind]} attempt]
  (mod (- (+ attempt trim wind) accept) ports))
(defn survey [{:keys [ports] :as yard}]
  ;; At most n-1 paid yes/no questions. Infer the last by exclusion.
  (loop [i 0 receipts []]
    (if (= i (dec ports))
      [i receipts]
      (let [ok (zero? (landing yard i))
            more (conj receipts {:arrival (inc i) :tried i :accepted? ok})]
        (if ok [i more] (recur (inc i) more))))))
(defn correct [n issued felt] (mod (- issued felt) n))
(defn travel
  "The outbound sight is relative to the deposit. Keep no absolute coordinates.
   trim is a persistent error at the animal's rudder. wind acts downstream."
  [n port trim wind change learning?]
  (let [yard (deposit n port)
        [depart seen] (survey yard)
        out (assoc yard :trim trim :wind wind)
        felt (landing out depart)
        command (if learning? (correct n depart felt) depart)
        back (update out :wind #(mod (+ % change) n))
        felt-again (landing back command)]
    {:supplies [{:tick 0 :by :keeper :deposit port}
                {:tick n :before :trial :rudder trim :wind wind}
                {:tick (inc n) :before :return :extra-wind change}]
     :sight (conj seen {:arrival n :tried depart :offset felt}
                  {:arrival (inc n) :tried command :offset felt-again})
     :policy (if learning? :replace :stay)
     :handoff {:n n :command command}
     :yard back :home? (zero? felt-again)
     :examiner {:old-command depart :miss felt}}))
(defn fly-again [{:keys [command]}] command)
(defn pupil
  "Given the shared corrected command, and ONE bit only in the ternary
   game, the pupil has to enact the old error, not just say 'wrong'."
  [{:keys [n command]} right?]
  (mod (+ command (if (or (= n 2) right?) 1 -1)) n))
(defn assay [n]
  (let [all (vec (for [port (range n) d (range 1 n) kind [:trim :wind]
                       change (range n) learn? [false true]]
                   (travel n port (if (= kind :trim) d 0) (if (= kind :wind) d 0) change learn?)))
        stable (filterv #(zero? (get-in % [:supplies 2 :extra-wind])) all)
        ok (filterv #(= :replace (:policy %)) stable)
        moves (group-by :handoff ok)
        old (fn [t] (get-in t [:examiner :old-command]))
        miss (fn [t] (get-in t [:examiner :miss]))
        worlds (group-by :sight ok)
        cost (fn [t] (- (count (:sight t)) 2))]
    (assert (every? #(= (:home? %) (= :replace (:policy %))) stable))
    (assert (= (count moves) n))
    (doseq [[state trials] moves]
      (assert (= (dec n) (count (set (map old trials)))))
      (doseq [t trials]
        (let [past (pupil state (= 1 (miss t)))]
          (assert (= past (old t)))
          (assert (= (miss t) (landing (:yard t) past)))
          (assert (zero? (landing (:yard t) (fly-again state)))))))
    ;; Matched counterfactuals. Same complete flight. Only the rudder
    ;; clamp changes the sensory histories, after the promise has been met.
    (let [clamps (mapv (fn [[sight ts]]
                         (assert (= 2 (count ts)))
                         (let [pair (mapv (fn [t]
                                            (let [k (fly-again (:handoff t))]
                                              {:tried k :arrival (+ n 3)
                                               :accepted? (zero? (landing (assoc (:yard t) :trim 0) k))}))
                                          ts)]
                           (assert (= #{true false} (set (map :accepted? pair))))
                           {:sight sight :clamp pair})) worlds)
          changed (filterv #(and (= :replace (:policy %))
                                 (pos? (get-in % [:supplies 2 :extra-wind]))) all)]
      (assert (not-any? :home? changed))
      (record! (str "flights-" n) {:trials all :clamps clamps})
      {:ports n :calibration-cost (set (map cost stable))
       :stable [(count ok) (count (filter :home? ok))]
       :stay-home (count (filter :home? (filter #(= :stay (:policy %)) stable)))
       :new-wind [(count changed) (count (filter :home? changed))]
       :old-actions-per-command (dec n) :same-sight-pairs (count worlds)
       :clamp-distinguishes (count clamps)})))
(show :home (mapv assay [2 3]))

;; Continuous wind that can change *after* the survey. For each learned
;; ternary command there are three indistinguishable return problems.
;; A second sight is an optional new move, not a gratuitous rescue.
(defn resurvey [trial]
  (let [{:keys [n command]} (:handoff trial)
        yard (:yard trial) err (landing yard command)
        fresh (correct n command err)]
    {:arrival (inc n) :second-sight err :at (+ n 2) :action fresh
     :hit (zero? (landing yard fresh))}))
(doseq [n [2 3]]
  (let [family (vec (for [w (range n)] (travel n 0 0 1 w true)))
        second-looks (mapv resurvey family)]
    (assert (apply = (map :handoff family)))
    (assert (= n (count (distinct (map :action second-looks)))))
    (assert (every? :hit second-looks))
    (record! (str "second-sight-" n) {:flights family :second-looks second-looks})))

;; Harder handoff. Use the SAME deposit, ruler and weather at handoff.
;; During calibration only, the bearing is displaced. Remove that offset
;; before the survey. No later inspection of the whole yard can reveal it.
(defn old-wind [n port past retain?]
  (let [now (deposit n port)
        [first-try receipts] (survey (assoc now :wind past))
        miss (landing now first-try)
        new (correct n first-try miss)
        learner (cond-> {:command new :n n} retain? (assoc :right? (= 1 miss)))
        handed {:yard now :learner learner :tick (inc n)}
        retry (pupil learner (:right? learner))]
    {:events (into [{:tick 0 :deposit port :old-wind past}]
                   (concat receipts [{:arrival n :wind 0 :try first-try :offset miss}
                                     {:arrival (inc n) :try new :offset (landing now new)}
                                     {:arrival (+ 2 n) :retry retry :offset (landing now retry)}]))
     :before {:yard now :learner {:n n :command first-try} :tick n}
     :handed handed :home? (zero? (landing now new)) :recreated? (= retry first-try)}))
(defn erasure [n keep]
  (let [trials (vec (for [port (range n) old (range 1 n)] (old-wind n port old keep)))
        size #(count (distinct (map % trials)))]
    (assert (every? :home? trials))
    (assert (= (size :before) (* n (dec n))))
    (assert (= (size :handed) (if keep (* n (dec n)) n)))
    (record! (str "old-wind-" n "-" keep) trials)
    {:holes n :keep keep :before (size :before) :after (size :handed)
     :lessons (count (filter :recreated? trials)) :trials (count trials)}))
(show :erasure [(erasure 2 false) (erasure 3 false) (erasure 3 true)])
