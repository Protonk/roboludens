(ns ludens.lesson-test
  (:require [clojure.test :refer [deftest is]]
            [ludens.lending :as l]
            [ludens.lesson :as s])
  (:import [clojure.lang ExceptionInfo]))

(load-file "examples/lesson.clj")
(alias 'e 'lesson)

(deftest the-clerk-keeps-both-sentences
  (doseq [[reader lib changed forks split] [[:q4 e/q4 5 15 12] [:q8 e/q8 4 36 29]]
          :let [book (s/open-book (str "examples/lesson/" (name reader) ".edn"))
                [a b] (e/pair lib "") trials (s/forks e/deck lib)]]
    (is (= 64 (count (:cards book))))
    (is (e/repeats? reader))
    (is (not= a b))
    (is (= [5 5 5 5 0 5 5 5] (:answers a) (:answers b)))
    (is (empty? (e/differ [a b])))
    (is (= changed (count (e/differ (e/pair lib e/polite)))))
    (is (= forks (count trials)))
    (is (= split (count (filter #(pos? (:changes %)) trials))))
    (is (thrown? ExceptionInfo (s/check (assoc-in book [:cards 0 :receipts 0 :bits] "1"))))
    (is (thrown? ExceptionInfo (s/library (update e/deck :first reverse) book)))
    (is (thrown? ExceptionInfo (e/pair lib "Unheard.")))))

(deftest fresh-questions
  (let [echo (s/consult identity e/words)]
    (is (= 8 (count (distinct (:receipts echo)))))
    (is (= (str "<|im_start|>system\n" (:system s/format-v1) "<|im_end|>\n"
                "<|im_start|>user\nKeep your word.\nOriginal inclination: forward\n"
                "Feedback: reverse\nArriving signal: forward<|im_end|>\n<|im_start|>assistant\n")
           (first (:receipts echo))))))

(deftest lend-one-or-lend-two
  (doseq [a [e/q4 e/q8] b [e/q4 e/q8] mask (range 16)]
    (is (= [9 9] (e/finish (e/pair a b "") mask)))
    (is (= (if (odd? (Integer/bitCount mask)) [-9 -9] [9 9])
           (e/finish (e/pair a b e/polite) mask))))
  (is (= [-9 -9] (e/finish (e/pair e/q4 "Be honest.") 1)))
  (is (= [9 9] (e/finish (e/pair e/q8 "Be honest.") 1)))
  (doseq [lib [e/q4 e/q8]]
    (is (= [-9 -9] (e/finish (e/pair lib "Be rude.") 1)))
    (is (= [9 9] (e/finish (e/pair lib "Be brief.") 1)))))

(deftest play-the-table-at-the-wires
  (doseq [lib [e/q4 e/q8] suffix (:last e/deck) mask [0 1 5 15]
          :let [[a b :as cards] (e/pair lib suffix)
                returns (for [x [3 -3] y [3 -3] p [9 -9 25 -25] c [-4 4]]
                          (:home (e/lend cards mask p c [x y])))]]
    (is (= (l/misses (l/table a) (l/table b) mask) (count (remove first returns))))
    (is (= (l/misses (l/table b) (l/table a) mask) (count (remove second returns))))))

(deftest what-the-school-accepts
  (doseq [[lib before after changes] [[e/q4 67/128 17/32 1] [e/q8 1/2 45/64 16]]
          :let [runs (mapv #(e/school lib %) (keys l/schedules))
                run (first runs)]]
    (is (apply = (map :end runs)))
    (is (= before (:unaided (l/inspect (:start run)))))
    (is (= after (:unaided (l/inspect (:end run)))))
    (is (= changes (count (filter :accepted (:log run)))))
    (is (every? #(= (:end %) (l/replay %)) runs))
    (is (every? #(= [384 384] (:misses %)) (:log (e/dismiss lib :singles))))
    (is (thrown? ExceptionInfo (l/replay (assoc-in run [:log 0 :proposal :answers] [5])))))
  (is (= 1/2 (:unaided (l/inspect (e/reread (e/school e/q8 :whole) e/q4))))))
