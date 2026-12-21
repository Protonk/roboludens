(ns ludens.continuation-test
  (:require [clojure.test :refer [deftest is]]
            [ludens.game :as game]
            [ludens.play :as play]
            [ludens.position :as position]
            [ludens.reader :as reader]
            [ludens.save :as save])
  (:import [clojure.lang ExceptionInfo]
           [java.nio.file FileAlreadyExistsException Files]))

(def split {:phase :split :echo true})
(def gang {:phase :gang})
(def openings [(assoc split :alter-echo [[0 :reply-first]])
               split
               (assoc split :alter-echo [[0 :reply-last]])])

(defn- opening [start]
  (:opening (play/comparison (play/trial start openings []))))

(deftest one-move-at-a-time
  (let [start (position/position "combat savoir." (repeat 3 "fair play."))
        first-move (play/then (play/play start) split)
        game (play/then first-move gang)
        waiting (assoc gang :witnesses [])
        choices [waiting (assoc waiting :forget false)]
        games (play/variants game 1 choices)
        resumed (play/variants (:end first-move) [gang] 1 choices)]
    (is (= game (play/play start [split gang])))
    (is (= 1 (count (:log first-move))))
    (is (= (mapv :end games) (mapv :end resumed)))
    (is (= choices (mapv #(get-in % [:log 1 :supplies]) games)))
    (is (= [:wait :wait] (mapv #(get-in % [:log 1 :events 0 :action]) games)))
    (is (every? nil? (vals (dissoc (play/latency games) :through))))
    (is (= [1 0] (:events-differ (play/latency [game (first games)]))))
    (is (thrown? ExceptionInfo (play/latency [game first-move])))
    (is (thrown? ExceptionInfo (play/latency [(first resumed) first-move])))
    (is (thrown? ExceptionInfo (play/variants game 2 choices)))
    (is (thrown? ExceptionInfo (play/variants (assoc game :end start) 1 choices)))))

(deftest inspect-a-later-paragraph
  (let [books (repeat 3 "fair play.")
        start (position/position "combat savoir." books)
        two (position/position "combat savoir.\n\ncombat savoir." (map #(str % "\n\n" %) books))
        game (play/play two [{:phase :split :skip-fit [1]} gang])
        event (get-in game [:log 0 :events 1])
        before (get-in (play/then (play/play start) {:phase :split}) [:end :clock :players])
        seen (play/view game 0 1)]
    (is (= (mapv reader/votes before) (:readers seen)))
    (is (= (:proposal event) (select-keys (:offer seen) [:forecast :yes :heard])))
    (is (= [(get-in event [:reply :yes])] (mapv :reply (:arrivals seen))))
    (is (= (:end game) (peek (play/replay game))))
    (is (thrown? ExceptionInfo (play/view game 0 2)))))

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

(deftest a-reading-copy
  (let [books ["At noon.\n\nWe meet." "At dusk.\n\nWhere’s René?" "At noon.\n\nWe meet."]
        here (position/position "À midi.\n\nOn se retrouve." books)]
    (with-file
      (fn [file]
        (is (thrown? ExceptionInfo (save/reading! file here 3)))
        (is (thrown? ExceptionInfo (save/reading! file (assoc here :books []) 0)))
        (is (not (.exists file)))))
    (doseq [book (range 3)]
      (with-file
        (fn [file]
          (is (= file (save/reading! file here book)))
          (is (thrown? FileAlreadyExistsException (save/reading! file here 1)))
          (is (= (books book) (slurp file :encoding "UTF-8"))))))))

(defn- porter [forecast]
  (let [giver (reader/reader 34 -1)
        x (reader/features (first (reader/listen giver "ter" :offer)))]
    (position/position "porter mot."
                       ["Meet me by the other door."
                        "Please wait for me right here."
                        "I will come back for you."]
                       {:players [(if (zero? forecast) giver (reader/learn giver x forecast))
                                  (reader/reader)]
                        :next [[0 0]]})))

(deftest a-reply-in-the-middle
  (let [brief (assoc split :nyem :all)
        here (porter 1)
        games (play/trial here (mapv #(assoc % :nyem [0]) openings) [])
        ordinary (play/play here [split])
        record (play/play here [brief])
        event #(get-in % [:log 0 :events 0])
        e (event record)]
    (is (= [[:nyem "e" "r"] ["e" :nyem "r"] ["e" "r" :nyem]]
           (mapv #(play/hearing % 0 0) games)))
    (is (= (event (second games)) e))
    (is (= {:token :nyem :reply true :beat 2} (get-in e [:arrivals 1])))
    (is (false? (get-in e [:reply :yes])))
    (is (= 1 (get-in e [:loan :reply])))
    (is (= (:move (event ordinary)) (:move e)))
    (is (= (get-in ordinary [:end :books]) (get-in record [:end :books])))
    (is (not= (get-in ordinary [:end :clock :players 0 :readout])
              (get-in record [:end :clock :players 0 :readout])))
    (let [v (play/view record 0 0)]
      (is (false? (get-in v [:reply :yes])))
      (is (true? (get-in v [:arrivals 1 :reply]))))
    (let [paid (play/onward record [gang gang])]
      (is (nil? (get-in paid [:end :loans 0])))
      (is (= (get-in here [:clock :players 0 :readout])
             (get-in paid [:end :clock :players 0 :readout]))))
    (with-file (fn [file]
                 (save/save! file record)
                 (is (= (play/then record gang) (play/then (save/open-game file) gang)))))
    (is (thrown? ExceptionInfo
                 (play/replay (update-in record [:log 0 :events 0 :arrivals 1] dissoc :token))))))

(deftest speaking-before-knowing
  (let [brief (assoc split :nyem :all)
        agree (porter -1)
        plain (play/play agree [split])
        answered (play/play agree [brief])]
    (is (= (game/step (porter 0) split) (game/step (porter 0) brief)))
    (is (= (game/step agree split) (game/step agree (assoc split :nyem []))))
    (is (= (:end plain) (:end answered)))
    (is (= ["e" :nyem "r"] (play/hearing answered 0 0)))
    (is (= ["e" :no "r"] (play/hearing plain 0 0)))
    (is (false? (get-in answered [:log 0 :events 0 :arrivals 1 :reply])))
    (doseq [move [{:phase :split :nyem :all} (assoc brief :alter-echo [[0 :mute]])]]
      (is (= [:nyem] (play/hearing (play/play agree [move]) 0 0))))
    (doseq [move [(assoc gang :nyem :all) (assoc split :nyem nil)
                  (assoc split :nyem [1]) (assoc split :nyem :mistakes)]]
      (is (thrown? ExceptionInfo (game/step agree move))))))

(deftest sitting-in
  (let [here (porter 0)
        guest (get-in (porter 1) [:clock :players 0])
        game (play/sit-in here 0 guest)
        move (assoc split :nyem :all)
        lent (play/then game move)
        other (reader/reader 200 1 {:twice :bias})
        later (play/sit-in (:end lent) 1 other)]
    (is (= (porter 1) (:start game)))
    (is (= here (get-in game [:intervention :before])))
    (is (= here (:start (play/sit-in (:start game) 0 (reader/reader 34 -1)))))
    (is (= ["e" :nyem "r"] (play/hearing lent 0 0)))
    (is (thrown? ExceptionInfo (play/sit-in (:end lent) 0 (reader/reader))))
    (is (thrown? ExceptionInfo (play/sit-in here 2 other)))
    (is (thrown? ExceptionInfo (play/sit-in here 0 :absent)))
    (is (= (:start later) (assoc-in (:end lent) [:clock :players 1] other)))
    (let [paid (play/onward later [gang gang])]
      (is (= (:readout guest) (get-in paid [:end :clock :players 0 :readout])))
      (is (= other (get-in paid [:end :clock :players 1])))
      (with-file (fn [file]
                   (save/save! file paid)
                   (is (= paid (save/open-game file))))))))

(deftest an-edited-ending
  (let [start (position/position "combat savoir." (repeat 3 "at noon."))
        lent (play/play start [split])
        path [:books 0 0]
        change [[path "why now."]]
        edited (assoc-in lent (into [:end] path) "why now.")
        revised (play/intervene (:end lent) change)
        continued (play/then revised gang)]
    (is (thrown? ExceptionInfo (play/then edited gang)))
    (is (thrown? ExceptionInfo (play/onward edited [])))
    (is (thrown? ExceptionInfo (play/intervene (:end lent) [[[:book 0 0] "why now."]])))
    (is (= (:end edited) (:start revised)))
    (is (= {:before (:end lent) :stage 1 :beat 2 :changes change}
           (:intervention revised)))
    (is (= (:end continued) (peek (play/replay continued))))
    (is (= revised (play/through continued 1)))
    (is (every? #(= (:intervention revised) (:intervention %))
                (play/variants continued 1 [gang (assoc gang :forget false)])))
    (is (thrown? ExceptionInfo
                 (play/replay (assoc-in continued [:intervention :changes 0 1] "other words."))))
    (with-file (fn [file]
                 (save/save! file continued)
                 (is (= continued (save/open-game file)))))))

(deftest changing-a-valid-saved-position
  (let [start (position/position "combat savoir." (repeat 3 "at noon."))]
    (with-file
      (fn [file]
        (save/save! file start)
        (let [original (slurp file :encoding "UTF-8")]
          (spit file (.replace ^String original "at noon." "at dusk.") :encoding "UTF-8")
          (is (thrown? ExceptionInfo (save/open-game file)))
          (spit file (second (clojure.string/split-lines original)) :encoding "UTF-8")
          (is (thrown? ExceptionInfo (save/open-game file)))
          (spit file (pr-str {:ludens 2 :kind :position :data start}) :encoding "UTF-8")
          (is (= start (save/open-game file))))))))

(deftest keep-the-appointment
  (let [table #(position/position % (repeat 3 "at noon.") {:next [[1 1]]})
        start (table "«savoir», savoir !")
        revised (table "«savoir», sentir !")
        move (play/substitute split 0 1 "sentir")
        tail [(assoc gang :witnesses []) gang]
        [ordinary changed] (play/variants start (cons split tail) 0 [split move])
        ready (play/play revised (cons split tail))
        visit (play/view changed 0 0)]
    (is (= ordinary (play/play start (cons split tail))))
    (is (= start (:start changed)))
    (is (= move (get-in changed [:log 0 :supplies])))
    (is (= {:place 1 :from "savoir" :to "sentir"} (:substitution visit)))
    (is (= [1 "sentir"] ((juxt :seat :word) visit)))
    (is (= (rest (play/replay ready)) (rest (play/replay changed))))
    (is (= (:source revised) (:source (:end changed)) (:french (:end changed))))
    (is (thrown? ExceptionInfo
                 (play/replay (assoc-in changed [:log 0 :events 0 :substitution :from] "voir"))))
    (with-file (fn [file]
                 (save/save! file changed)
                 (is (= changed (save/open-game file)))))))

(deftest before-the-second-visit
  (let [start (position/position "combat savoir.\n\ncombat savoir."
                                 (repeat 3 "at noon.\n\nat noon.") {:next [[0 0] [1 1]]})
        game (play/play start [(play/substitute split 1 1 "mentir")])
        [a b] (get-in game [:log 0 :events])]
    (is (= ["combat savoir." "combat mentir."] (:source (:end game))))
    (is (nil? (:substitution a)))
    (is (= 2 (:beat a) (:start b)))
    (is (= "mentir" (:word b) (get-in (play/view game 0 1) [:substitution :to])))))

(deftest one-word-when-the-loan-is-home
  (let [start (position/position "combat savoir." (repeat 3 "at noon.") {:next [[1 1]]})
        lent (play/play start [split])
        wait (assoc gang :witnesses [])
        waiting (play/then lent wait)
        move (play/substitute gang 0 1 "rêver")]
    (doseq [game [lent waiting]]
      (is (thrown? ExceptionInfo (play/then game move))))
    (let [returned (play/then waiting gang)
          changed (play/then returned move)]
      (is (= ["combat rêver."] (:source (:end changed))))
      (is (= (dissoc (:end returned) :number :source :french)
             (dissoc (:end changed) :number :source :french))))
    (doseq [edit [nil [0 1] [0 1 "un" "deux"] [-1 1 "rêver"] [1 1 "rêver"]
                  [0 2 "rêver"] [0 1 ""] [0 1 "deux mots"] [0 1 "mot."] [0 1 "du"]]]
      (is (thrown? ExceptionInfo (game/step start (assoc split :substitute edit)))))))

(deftest each-fit-travels-with-its-reader
  (doseq [options [{:twice :bias} {:twice :feedback}]]
    (let [start (position/position "combat savoir.\n\ncombat savoir."
                                   (repeat 3 "at noon.\n\nat noon.")
                                   {:players [(reader/reader) (reader/reader 0 -1 options)]
                                    :next [[0 0] [0 1]]})
          game (play/play start [split (assoc gang :forget false) split])
          here (:end game)]
      (is (= [10 11] (mapv #(count (:features %)) (:loans (second (play/replay game))))))
      (is (= [10 11] (mapv #(count (get-in here [:kept % :rhs])) [0 1])))
      (is (thrown? ExceptionInfo (position/check (update-in here [:clock :players 1] dissoc :twice))))
      (with-file (fn [file]
                   (save/save! file here)
                   (let [saved (save/open-game file)]
                     (is (= here saved))
                     (is (= (:end (play/play saved [gang gang]))
                            (:end (reduce play/then game [gang gang]))))))))))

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

(deftest an-order-on-return
  (let [start (position/position "combat savoir." (repeat 3 "at noon.") {:next [[0 0]]})
        walk (assoc gang :order :walk :order-on :return)
        game #(play/play start [%1 %2])
        forget (game split walk)
        keep (game split (assoc walk :forget false))
        skip (game (assoc split :skip-fit [0]) walk)
        order #(get-in % [:log 1 :events 0 :order])]
    (is (some? (order forget)))
    (is (= (order forget) (order keep) (order skip)))
    (is (= (:end forget) (:end skip)))
    (is (not= (:end forget) (:end keep)))
    (is (= (:end forget) (:end (game split (dissoc walk :order-on)))))
    (is (nil? (order (game split (assoc walk :order-on :forget :forget false)))))
    (is (nil? (order (game (assoc split :skip-fit [0]) (dissoc walk :order-on)))))
    (doseq [rule [:turn :sign]]
      (let [move (assoc walk :order rule :forget false)
            miss (assoc move :witnesses [])
            later (play/play start [split miss miss])]
        (is (some? (order (game split move))))
        (is (= [:lend :wait :return] (mapv #(get-in % [:events 0 :action]) (:log later))))
        (is (nil? (get-in later [:log 2 :events 0 :order])))))
    (is (thrown? ExceptionInfo (game split (assoc walk :order-on :never))))
    (is (thrown? ExceptionInfo (game split (dissoc walk :order))))
    (with-file (fn [file] (save/save! file keep) (is (= keep (save/open-game file)))))))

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
