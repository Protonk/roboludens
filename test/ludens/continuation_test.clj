(ns ludens.continuation-test
  (:require [clojure.test :refer [deftest is]]
            [ludens.game :as game]
            [ludens.play :as play]
            [ludens.position :as position]
            [ludens.reader :as reader]
            [ludens.save :as save])
  (:import [clojure.lang ExceptionInfo]
           [java.nio.file Files]))

(def split {:phase :split :echo true})
(def gang {:phase :gang})
(def openings [(assoc split :alter-echo [[0 :reply-first]])
               split
               (assoc split :alter-echo [[0 :reply-last]])])

(defn- opening [start]
  (:opening (play/comparison (play/trial start openings []))))

(deftest what-arrived
  (let [books (repeat 3 "fair play.")
        start (position/position "combat savoir." books)
        stopped (fn [a b]
                  (position/position "porter mot." books
                                     {:players [(reader/reader a -1) (reader/reader b -1)]
                                      :tape "T"}))
        visits [(position/position "Au." books)
                (:end (play/play start [split]))
                (stopped 0 0) (stopped 34 1) start]
        reports (mapv opening visits)]
    (is (= [:no-site :outstanding :lend :lend :lend] (mapv :action reports)))
    (is (= [0 1 0 0 0] (mapv :stage reports)))
    (is (= [0 0 1 2 3] (mapv :distinct-orders reports)))
    (is (= [[:no "e"] [:no "e"] ["e" :no]] (:heard (reports 3))))
    (is (= 1 (:distinct-positions (peek reports))))
    (is (= 3 (count (distinct (:heard (peek reports))))))))

(defn- with-file [f]
  (let [path (Files/createTempDirectory "ludens" (make-array java.nio.file.attribute.FileAttribute 0))
        file (.resolve path "game.edn")]
    (try (f (.toFile file))
         (finally (Files/deleteIfExists file) (Files/deleteIfExists path)))))

(deftest fair-play
  (let [start (position/position "combat savoir." (repeat 3 "fair play."))
        turn (fn [order] {:phase :gang :order :turn :witnesses order})
        games (play/trial start openings [(turn [0 1 2])])
        other (play/play start [split (turn (list 2 1 0))])
        book #(get-in % [:log 1 :events 0 :order :book])]
    (is (= [2 2 2] (mapv book games)))
    (is (= 0 (book other)))
    (is (vector? (get-in other [:log 1 :supplies :witnesses])))
    (is (thrown? ExceptionInfo (play/comparison (assoc games 1 other))))
    (doseq [unordered [#{0 1 2} (sorted-set-by > 0 1 2)]]
      (is (thrown? ExceptionInfo (game/step start (turn unordered))))
      (is (thrown? ExceptionInfo
                   (play/replay (assoc-in other [:log 1 :supplies :witnesses] unordered)))))
    (with-file (fn [file]
                 (save/save! file other)
                 (is (= other (save/open-game file)))))))

(deftest two-loans-to-one-reader
  (let [start (position/position "combat savoir.\n\ncombat savoir."
                                 (repeat 3 "at noon.\n\nat noon.") {:next [[0 0] [0 0]]})
        lent (:end (play/play start [split]))
        seat [:clock :players 0]
        loan (first (:loans lent))
        one (reader/learn (reader/reader) (:features loan) (:reply loan))
        flipped (update-in lent [:loans 1 :reply] -)]
    (doseq [broken [(assoc-in lent seat (reader/reader))
                    (assoc-in lent seat one)
                    (update-in lent [:clock :players] (comp vec reverse))
                    (assoc-in lent [:loans 1 :features] nil)
                    flipped]]
      (is (thrown? ExceptionInfo (position/check broken)))
      (is (thrown? ExceptionInfo (play/play broken [gang]))))
    (with-file (fn [file]
                 (is (thrown? ExceptionInfo (save/save! file flipped)))
                 (spit file (pr-str {:ludens 2 :kind :position :data flipped}))
                 (is (thrown? ExceptionInfo (save/open-game file)))))
    (is (= reader/blank-fit (get-in (:end (play/play lent [gang])) (conj seat :readout))))
    (is (= (:readout one)
           (get-in (position/position "Au." (repeat 3 "now.") {:players [one (reader/reader)]})
                   [:kept 0])))))

(deftest leave-a-loan-for-someone-else
  (let [start (position/position "combat savoir." (repeat 3 "fair play."))
        moves [split (assoc gang :forget false) split]
        game (play/play start moves)
        here (:end game)
        other [(assoc gang :witnesses []) (assoc gang :witnesses []) split]]
    (is (some? (get-in here [:loans 0 :features])))
    (is (some? (get-in here [:kept 0])))
    (is (thrown? ExceptionInfo (position/check (dissoc here :kept))))
    (with-file
      (fn [file]
        (save/save! file here)
        (let [next-game (play/play (save/open-game file) other)]
          (is (= (:end (play/play start (into moves other))) (:end next-game)))
          (is (= (mapv :number (play/replay next-game)) [3 4 5 6])))))
    (doseq [[kind old expected] [[:position (dissoc here :kept) here]
                                 [:game (update game :end dissoc :kept) game]]]
      (with-file (fn [file]
                   (spit file (pr-str {:ludens 1 :kind kind :data old}))
                   (is (= expected (save/open-game file))))))))
