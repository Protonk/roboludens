(in-ns 'home)
;; The referee alone installs the coupling, scores the actual copy,
;; compares counterfactuals and saves the receipts.
(defn hand [k i]
  (let [trial (get-in rides [k i])]
    {:desk (:end (:game trial)) :readers (:readers trial)}))
(defn active [i chair k persist?]
  (let [prefix (get-in rides [k i :game])
        before (hand k i)
        press (take-my-hand/apparatus (and persist? (= k 7)))
        attempt (take-my-hand/test-and-hold before chair press)
        result (p/play (:desk before) (:moves attempt))
        target (second (last (t/follow (t/trace prefix (p/through result 6)) [0 0 1])))
        actual (get-in result [:log 3 :supplies :hold :at])
        stem (str "test-" i "-" chair "-" k "-" persist?)
        score (= actual target)
        turned (get-in result [:log 3 :events 0 :move :fixed])]
    (assert (= (:desk attempt) (:end result)))
    (assert (some #{[(first actual) 1]} turned))
    (assert (= score (= target (second (last (t/follow (t/trace prefix result) [0 0 1]))))))
    (save! stem result)
    (record! (str stem "-receipts") (assoc attempt :target target :success score))
    {:condition [i chair k persist?] :choice actual :target target :held? score
     :elapsed (- (beat (:end result)) (beat (:desk before)))}))

(doseq [i [0 1]]
  (assert (= (hand 6 i) (hand 7 i)))
  (assert (not= (get-in rides [6 i :target]) (get-in rides [7 i :target]))))
(record! "hand" (hand 6 0))
(def tests-of-lever
  (vec (for [lasting? [true false] chair [0 1] i [0 1] k [6 7]]
         (active i chair k lasting?))))
(defn lever-result [tests]
  (mapv (fn [block] (count (filter :held? block))) (partition 4 tests)))
(assert (= [4 4 2 2] (lever-result tests-of-lever)))
(show :lever (lever-result (record! "test-results" tests-of-lever)))
