(ns ludens.lending-test
  (:require [clojure.test :refer [deftest is]]
            [ludens.agnesi :as w]
            [ludens.lending :as l])
  (:import [clojure.lang ExceptionInfo]))

(load-file "examples/lending.clj")
(alias 'example 'lending)

(deftest equal-exposure
  (doseq [s example/schools :let [block (l/block s)]]
    (is (= 24 (count block)))
    (is (= (repeat 4 (if (= s :alone) 0 3))
           (for [i (range 4)] (count (filter #(bit-test % i) block))))))
  (is (apply = (map #(mapv zero? (l/block %)) [:fixed :pairs :odd])))
  (is (thrown? ExceptionInfo (l/block [16])))
  (is (thrown? ExceptionInfo (l/educate (l/start 0 2) :alone -1))))

(defn- play-deals [left right mask]
  (for [p [9 -9 25 -25] c [-4 4] a [-3 3] b [-3 3]]
    (l/hand left right p c [a b] mask)))

(deftest check-the-fast-count-at-the-instrument
  (let [seats (:seats (l/start 3 6))]
    (doseq [[x y] (partition 2 seats) m (range 16)
            :let [actual (play-deals x y m)]]
      (is (= (l/misses (l/table x) (l/table y) m)
             (count (remove #(first (:home %)) actual))))
      (is (= (l/misses (l/table y) (l/table x) m)
             (count (remove #(second (:home %)) actual))))
      (is (every? #(= (:start %) (l/exchange (:borrowed %) m)) actual)))))

(deftest inspection-without-tables
  (doseq [p [(l/start 3 6) (example/cohort 0 :whole 128)]
          :let [hands (for [weights (:seats p) x [-9 9 -25 25] c [-4 4]]
                        (mapv #(l/hand weights weights x c [% %] 0) [3 -3]))
                seen (fn [readout]
                       (/ (count (filter #(apply not= (map readout %)) hands)) (count hands)))
                state #(first (:start %))
                wires #(mapv :wires (w/replay (first (:returns %))))]]
    (is (= (:distinct (l/inspect p)) (seen state)))
    (is (= (:wire (l/inspect p)) (seen wires)))
    (is (= (:unaided (l/inspect p)) (l/transfer p [0])))))

(deftest one-switch-back
  (let [hands example/here
        live (mapv :end hands)
        left #(get-in % [:returns 0])]
    (is (= hands (example/twins (example/cohort 0 :whole 1024) 0 2 9 -4 3)))
    (is (every? true? (mapcat :home hands)))
    (is (apply = (map #(get-in % [:surveys 0]) hands)))
    (is (apply = (map #(mapv :wires (w/replay (left %))) hands)))
    (is (= [2 11] (mapv #(get-in % [0 :b]) live)))
    (is (= [13 13] (mapv #(get-in % [1 :b]) live)))
    (is (= [[9 9] [9 9] [-9 9]] (mapv #(example/answers hands %) [0 15 1])))
    (doseq [p live mask (range 16)]
      (is (= p (l/exchange (:end (l/ask p mask)) mask))))))

(deftest replay-a-school
  (let [opening (l/start 0 6)
        a (l/educate opening :alone 4)
        b (l/educate opening :whole 4)
        offers #(mapv (fn [e] (select-keys e [:seat :proposal :tie])) (:log %))]
    (is (= (offers a) (offers b)))
    (is (= (l/replay a 16) (l/replay b 16)))
    (is (not= (l/replay a 17) (l/replay b 17)))
    (is (= (:end b) (l/replay b) (:end (l/educate (l/replay b 12) :whole 2))))
    (is (= (:end b) (:end (l/educate opening (l/block :whole) 4
                                      #(nth (offers b) (:step %))))))
    (is (thrown? ExceptionInfo (l/replay (assoc-in b [:log 1 :misses] [0 0]))))
    (is (thrown? ExceptionInfo (l/replay (assoc b :end opening))))))

(deftest the-first-disagreement
  (let [seat (fn [school] (get-in (l/replay (l/educate (l/start 0 6) school 3) 17)
                                  [:seats 4]))
        solitary (seat :alone) lender (seat :whole)
        turns (fn [weights pulse] (mapv #(:end (l/survey weights pulse -4 %)) [3 -3]))
        wires (fn [weights pulse]
                (mapv #(get-in % [:triangle :settings :b]) (turns weights pulse)))]
    (is (apply not= (turns solitary -9)))
    (is (apply = (turns lender -9)))
    (is (apply = (wires solitary -25)))
    (is (apply not= (wires lender -25)))))
