(ns ludens.trace-test
  (:require [clojure.test :refer [deftest is]]
            [ludens.exchange :as exchange]
            [ludens.play :as play]
            [ludens.position :as position]
            [ludens.reader :as reader]
            [ludens.text :as text]
            [ludens.trace :as trace])
  (:import [clojure.lang ExceptionInfo]))

(defn- rows [frame]
  (mapv (fn [book] (mapv #(text/cut text/words %) book)) (:books frame)))

(deftest many-paragraphs
  (let [start (position/position "combat savoir.\n\nporter mot."
                                 ["blue blue green.\n\nhere."
                                  "yes.\n\naway and back."
                                  "my own.\n\none two three four."])
        moves (cycle [{:phase :split :carry true} {:phase :gang :order :walk}])
        here (:end (play/play start (take 7 moves)))
        game (play/play here (take 26 (rest moves)))
        frames (trace/trace game)
        first-rows (rows (first frames))
        locations #(frequencies (mapcat identity (mapcat identity (:origins %))))]
    (is (= (range 7 34) (map :number frames)))
    (is (apply = (map locations frames)))
    (is (every? (fn [frame]
                  (= (rows frame)
                     (mapv (fn [book]
                             (mapv (fn [row] (mapv #(get-in first-rows %) row)) book))
                           (:origins frame))))
                frames))
    (is (every? (fn [[stage at]]
                  (= [2 1 3] (get-in (:origins (play/at frames stage)) at)))
                (trace/follow frames [2 1 3])))
    (is (thrown? ExceptionInfo (trace/follow frames [2 1 4])))
    (is (thrown? ExceptionInfo (trace/trace (assoc game :end here))))))

(deftest same-spelling
  (let [start (position/position "combat savoir." (repeat 3 "at at at.")
                                 {:players [(reader/reader) (reader/reader 255 -1)]
                                  :next [[0 0]] :tape "HT"})
        game (play/play start [{:phase :split :carry true}])
        [before after] (trace/trace game)]
    (is (= (:books before) (:books after)))
    (is (some #(and (:reversed %) (not (:distinct %)))
              (get-in game [:log 0 :events 0 :move :carried])))
    (is (= [[0 0 2] [0 0 1] [0 0 0]] (get-in after [:origins 2 0])))
    (is (= [:b :a :c] (exchange/swap-neighbors [:c :a :b] 2)))))

(deftest no-joining-across-a-break
  (let [books ["hors de. combat\n\nend." "hors de\n\ncombat" "before, hors de combat\n\nend."]
        frames (trace/trace (play/play (position/position "Un.\n\nDeux." books)))]
    (is (= [{:stage 0 :at [2 0 1] :origins [[2 0 1] [2 0 2] [2 0 3]]}]
           (trace/appearances frames "hors de combat")))
    (is (thrown? ExceptionInfo (trace/appearances frames "...")))))
