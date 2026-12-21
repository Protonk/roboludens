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

(defn- at-the-clock []
  (position/position "combat savoir."
                     ["In the battle." "We play again." "I saw the clock."]
                     {:players [(reader/reader) (reader/reader 255 -1)]
                      :next [[0 0]] :tape "HT"}))

(deftest around-a-held-word
  (let [split {:phase :split :carry true}
        [plain held whole missed]
        (play/variants (at-the-clock) [split] 0
                       [split (play/hold split [0 0 0] 1)
                        (play/hold split [1 0 0] 3) (play/hold split [2 0 0] 1)])
        [before after] (trace/trace held)]
    ;; The first strip travels backwards. “We” goes where “In” was bound.
    (is (= ["In play again." "saw the clock." "I battle the We."]
           (position/manuscripts (:end held))))
    (is (= ["saw the clock." "We play again." "I battle the In."]
           (position/manuscripts (:end whole))))
    (is (= [0 0 0] (get-in after [:origins 0 0 0])))
    (is (= [1 0 0] (get-in after [:origins 2 0 3])))
    (is (= (frequencies (flatten (rows before))) (frequencies (flatten (rows after)))))
    (is (apply = (map #(dissoc (:end %) :books) [plain held whole missed])))
    (is (= (:end plain) (:end missed)))
    (is (= [0 0] (:events-differ (play/latency [plain missed]))))
    (is (nil? (:exchanges-differ (play/latency [plain missed]))))
    (is (= [0 0] (:exchanges-differ (play/latency [plain held]))))))

(deftest across-the-last-place
  (let [start (assoc (at-the-clock) :bookmarks [[0 2]])
        walk {:phase :gang :order :walk}
        [plain held] (play/variants start [{:phase :split :carry true} walk walk] 2
                                    [walk (play/hold walk [0 0 0] 1)])
        order (:order (play/view held 2 0))
        [_ _ before after] (trace/trace held)]
    (is (= ["again" "We"] (:words order)))
    (is (and (:changed order) (:passed order) (not (exchange/swaps? order))))
    (is (= [[0 0]] (:fixed order)))
    (is (= (:origins before) (:origins after)))
    (is (= (dissoc (:end plain) :books) (dissoc (:end held) :books)))
    (is (= [2 0] (:exchanges-differ (play/latency [plain held]))))
    (is (= 3 (:pages-differ (play/latency [plain held]))))))

(deftest the-copies-outlast-the-reader
  (let [split {:phase :split :carry true}
        gang {:phase :gang}
        first-game (play/play (at-the-clock) [split gang gang])
        here (:end first-game)
        next-game (play/play here [split])
        new-reader (play/sit-in here 0 (reader/reader 65 1))
        after (play/play (:end new-reader) [split])
        joined (trace/trace first-game new-reader after)
        replaced (play/intervene here [[[:books 0 0] (get-in here [:books 0 0])]])]
    (is (= (trace/trace (play/then first-game split)) (trace/trace first-game next-game)))
    (is (= [0 1 2 3 4] (mapv :number joined)))
    (is (= (trace/trace first-game) (pop joined)))
    (is (= (trace/trace first-game (play/then new-reader split)) joined))
    (is (thrown? ExceptionInfo (trace/trace first-game after)))
    (is (thrown? ExceptionInfo (trace/trace first-game replaced)))
    (is (thrown? ExceptionInfo (trace/trace first-game (play/intervene here [[[:number] 4]]))))
    (is (thrown? ExceptionInfo (trace/trace first-game (assoc next-game :end here))))))

(deftest hold-a-copy-among-equals
  (let [p (position/position "combat savoir.\n\nporter mot." (repeat 3 "at at.\n\nat at."))
        split {:phase :split}
        [plain held] (play/variants p [split] 0 [split (play/hold split [2 1 0] 1)])
        origins #(-> % trace/trace peek :origins)]
    (is (= (:end plain) (:end held)))
    (is (= (mapv first (origins plain)) (mapv first (origins held))))
    (is (not= (origins plain) (origins held)))
    (is (= [2 1 0] (get-in (origins held) [2 1 0])))
    (is (= [0 1] (:exchanges-differ (play/latency [plain held]))))
    (is (thrown? ExceptionInfo (play/replay (update-in held [:log 0 :events 1 :move] dissoc :fixed))))
    (doseq [bad [nil [] {:at [0 0 0] :width 1 :unknown true}
                 {:at [0 0] :width 1} {:at [0 0 0] :width 0}
                 {:at [0 0 1] :width 2} {:at [0 2 0] :width 1} {:at [3 0 0] :width 1}
                 {:at [0 -1 0] :width 1} {:at [0 0 0] :width Long/MAX_VALUE}]]
      (is (thrown? ExceptionInfo (play/play p [(assoc split :hold bad)]))))))

(deftest no-joining-across-a-break
  (let [books ["hors de. combat\n\nend." "hors de\n\ncombat" "before, hors de combat\n\nend."]
        frames (trace/trace (play/play (position/position "Un.\n\nDeux." books)))]
    (is (= [{:stage 0 :at [2 0 1] :origins [[2 0 1] [2 0 2] [2 0 3]]}]
           (trace/appearances frames "hors de combat")))
    (is (thrown? ExceptionInfo (trace/appearances frames "...")))))
