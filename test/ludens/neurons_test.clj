(ns ludens.neurons-test
  (:require [clojure.test :refer [deftest is]]
            [ludens.fit :as fit]
            [ludens.neurons :as neurons]
            [ludens.reader :as reader])
  (:import [clojure.lang ExceptionInfo]))

;; Count one majority at a time, independently of how tick packs the votes.
(defn- one-at-a-time [fast b]
  (let [bit (fn [x i] (if (bit-test x (mod i 8)) 1 0))]
    (reduce (fn [out i]
              (let [yes (+ (bit fast (dec i)) (bit b i) (bit b (inc i)))]
                (if (>= yes 2) (bit-set out i) out)))
            0 (range 8))))

(deftest every-transition
  (let [mismatch (first (for [fast (range 256) b (range 256)
                              :let [expected (one-at-a-time fast b)]
                              :when (not (= expected (neurons/tick fast b)
                                            (neurons/tick fast (unchecked-byte b))))]
                          [fast b expected]))]
    (is (nil? mismatch) (pr-str mismatch))))

(deftest a-reply-breaks-a-tie
  (is (every? true?
              (for [fast (range 256) slow [-1 1] yes [true false]
                    :let [reply (if yes 1 -1)
                          expected (if (= slow reply) slow (if (bit-test fast 4) 1 -1))]]
                (= expected (neurons/observe fast slow yes))))))

(deftest a-hand-can-go-down-before-the-letter-ends
  (let [ticks (reductions neurons/tick 0 (.getBytes "é" "UTF-8"))
        [player offer] (reader/listen (reader/reader) "éa" :offer)]
    (is (= [0 193 129] ticks))
    (is (= [false true false] (mapv neurons/raised? ticks)))
    (is (= 2 (:heard offer)))
    (is (= 33 (:fast player)))))

(deftest reading-the-votes
  (let [wrong (first
               (for [fast (range 256) slow [-1 1] forecast [-1 0 1]
                     :let [xs (mapv #(if (bit-test fast %) 1 -1) (range 8))
                           hands (map xs [0 2 6])
                           votes (conj (mapv xs [1 3 5 7]) slow forecast forecast)]
                     :when (not (and (= (conj xs slow 1) (neurons/features fast slow))
                                     (= (xs 4) (neurons/feedback fast))
                                     (= (pos? (reduce + hands)) (neurons/raised? fast))
                                     (= (pos? (reduce + votes)) (neurons/answer? fast slow forecast))))]
                 [fast slow forecast]))]
    (is (nil? wrong) (pr-str wrong))))

(deftest no-silent-truncation
  (let [r (reader/reader)
        x (reader/features r)
        wider (conj (pop x) -1 1)]
    (doseq [wrong [(pop x) wider]]
      (is (thrown? ExceptionInfo (fit/predict (:readout r) wrong)))
      (is (thrown? ExceptionInfo (reader/learn r wrong 1)))
      (is (thrown? ExceptionInfo (reader/forget (reader/learn r x 1) wrong 1))))
    (with-redefs [neurons/features (constantly wider)]
      (is (thrown? ExceptionInfo (reader/listen r "a" :offer)))
      (let [fresh (reader/reader)
            learned (reader/learn fresh wider 1)]
        (is (= 11 (count (get-in learned [:readout :rhs]))))
        (is (= 12 (get-in learned [:readout :det])))
        (is (= fresh (reader/forget learned wider 1)))))))
