(ns ludens.concordance-test
  (:require [clojure.test :refer [deftest is]]
            [ludens.concordance :as c]
            [ludens.journey :as journey]
            [ludens.play :as play]
            [ludens.position :refer [manuscripts]]
            [ludens.save :as save]
            [ludens.trace :as trace])
  (:import [clojure.lang ExceptionInfo]
           [java.nio.file Files]))

(binding [*out* (java.io.StringWriter.)] (load-file "examples/hors.clj"))

(deftest what-the-reader-can-see
  (let [gap (c/cover "Il est hors de prix pour nous." 4)
        cue (c/reveal gap 2 0)
        next-cue (c/reveal gap 3 0)
        absent (c/reveal gap 3 1)
        table (c/index [cue next-cue absent]
                       [[:a "Il est HORS\r\nde prix. Hors de doute."]
                        [:b "Hors de doute. Hors de. Combat. Hors de\n\ncombat."]])]
    (is (= [["il" "est" "hors" "de"] ["pour" "nous"]] gap))
    (is (= {:occurrences 2 :passages 1 :books 2}
           (get (c/summary (c/ask table cue)) "doute")))
    (is (= #{"doute" "prix"} (set (keys (:answers (c/ask table cue))))))
    (is (= "prix" (c/choose (c/ask table next-cue) :unique)))
    (is (empty? (:answers (c/ask table absent))))
    (is (= [:silent :several :unindexed]
           (mapv #(:status (c/ask table %)) [absent cue [["prix"] []]])))
    (is (thrown? ExceptionInfo (c/ask table [[] []])))
    (is (thrown? ExceptionInfo (c/index [cue] [[:a "one"] [:a "two"]])))
    (is (thrown? ExceptionInfo (c/reveal gap 0 0)))
    (is (thrown? ExceptionInfo (c/cover "hors de" 2)))))

(deftest the-three-places
  (let [cues (subvec (questions/across (first questions/french)) 1 4)
        table (c/index cues [[:book "First _hors de combat_."]])
        hearings (mapv #(c/ask table %) cues)]
    (is (= ["hors" "de" "combat"] (mapv #(:phrase (c/delivery % {})) hearings)))
    (is (= (repeat 3 "hors de combat")
           (map #(:phrase (c/delivery % {:span (mapv count (:cue %))})) hearings)))
    (is (= [[[:book 2]]] (get-in hearings [1 :answers "de"])))))

(deftest no-answer-in-the-departure
  (let [record hors/blind
        step (get-in record [:log 0 :steps 0])
        w (get-in step [:consultation :hearing])]
    (is (not (re-find #"combat" (:departure step))))
    (is (= "He is hors de combat for the day." (journey/replay record)))
    (is (= w (:hearing hors/receipt)))
    (is (every? #(= w (get-in % [:en :more 0])) hors/hearings))
    (is (= {"combat" {:occurrences 8 :passages 8 :books 1}} (c/summary w)))
    (is (= {:action :deliver :beat 3 :word "combat" :phrase "hors de combat"}
           (peek (:events step))))
    (is (= (journey/replay record) (journey/replay record hors/shelves)))
    (doseq [[path value] [[[:consultation :word] "prix"]
                          [[:consultation :hearing :answers] {}]
                          [[:consultation :hearing :answers "combat"] [[[1 0]]]]
                          [[:consultation :after] "."]
                          [[:events 2 :beat] 0]]]
      (is (thrown? ExceptionInfo
                   (journey/replay (assoc-in record (into [:log 0 :steps 0] path) value)))))))

(deftest after-the-delivery
  (is (= (mapv journey/replay hors/books) (manuscripts (:start hors/game))))
  (is (= [9 0] (:exchanges-differ (play/latency (subvec hors/controls 1)))))
  (is (= [13 0] (:exchanges-differ (play/latency (subvec hors/controls 0 2)))))
  (let [present? (fn [stage]
                   (boolean (some #(re-find #"hors de combat" %)
                                  (manuscripts (hors/history stage)))))]
    (is (= [true false true false true false] (mapv present? [10 11 13 17 21 28]))))
  (is (= [2 1 1 2] (for [{:keys [stage origins]} hors/appearances
                           :when (#{4 5 13 21} stage)] (first (peek origins))))))

(deftest a-question-without-a-delivery
  (let [silent (hors/cross (hors/consult (:nature hors/shelves) hors/frame))
        split (hors/cross (hors/consult (:fr hors/shelves) hors/frame))
        trio [hors/action silent split]
        ask #(get-in % [:log 0 :steps 0 :events 2])
        moves (take 4 hors/moves)
        games (mapv #(play/from-journeys [% hors/action hors/action] moves) trio)]
    (is (= [nil :silent :several] (mapv (comp :status ask) trio)))
    (is (= [:ask :ask] (mapv (comp :action ask) [silent split])))
    (is (= [3 3] (mapv (comp :beat ask) [silent split])))
    (is (apply = (map #(journey/replay % hors/shelves) trio)))
    (is (= 3 (count (distinct games))))
    (is (apply = (map play/replay games)))
    (is (= trio (mapv (comp first :journeys) games)))
    (is (thrown? ExceptionInfo (play/replay (assoc-in (first games) [:journeys 0] hors/combat))))
    (is (every? #(= (:journeys (last games)) (:journeys %))
                (play/variants (last games) 0 [{:phase :split} {:phase :split :echo true}])))))

(deftest what-counts-as-evidence
  (let [hearing (get-in hors/hearings [0 :fr :more 0])
        decision (c/delivery hearing (assoc hors/frame :rule [:supply "combat"]))
        amended (assoc-in hors/blind [:log 0 :steps 0 :consultation :hearing :answers "combat"]
                          [[[9104 1]]])]
    (is (= "hors de combat" (:phrase decision)))
    (is (= 21 (count (get-in decision [:hearing :answers]))))
    (is (= 6 (count (:editions hearing))))
    (is (thrown? ExceptionInfo (c/choose hearing [:supply "xyz"])))
    (is (nil? (c/choose (:hearing hors/receipt) :withhold)))
    (is (= (journey/replay hors/blind) (journey/replay amended)))
    (is (thrown? ExceptionInfo (journey/replay amended hors/shelves)))
    (is (thrown? ExceptionInfo
                 (journey/replay hors/blind (assoc-in hors/shelves [:en :editions 9104] "new"))))))

(deftest departure-no-longer-indexed
  (let [source (str (first questions/french) "\n\nIl est hors de combat.")
        record (journey/journey source hors/route hors/witness)
        leg (get-in record [:log 1 :steps 0])]
    (is (= "Il est horsat de comb." (:departure leg)))
    (is (= :unindexed (get-in leg [:consultation :hearing :status])))
    (is (= :ask (:action (last (:events leg)))))
    (is (= hors/plain (:translated leg)))
    (is (string? (journey/replay record hors/shelves)))))

(deftest a-leading-question
  (let [cue [[] ["de" "combat"]]
        hearing (c/ask (:en hors/shelves) cue)
        leading (fn [question]
                  (journey/journey "Il est hors de ___ pour la journée." hors/route
                    (constantly (c/delivery hearing (assoc hors/frame :span [0 2]
                                                          :question question)))))
        gap #(get-in % [:log 0 :steps 0 :events 2 :question])
        supplied (leading :given)]
    (is (= :between (:gap (gap hors/blind))))
    (is (= :word (:gap (gap hors/supplied))))
    (is (thrown? ExceptionInfo (leading (gap hors/blind))))
    (is (thrown? ExceptionInfo (leading nil)))
    (is (= :given (gap supplied)))
    (is (= (journey/replay supplied hors/shelves) (journey/replay hors/blind hors/shelves)))
    (is (= [["est"] ["de" "combat"]]
           (c/cue "Il est hors de combat." {:place 2 :gap :word :left 1 :right 2})))))

(deftest hand-over-the-earlier-exchanges
  (let [game (play/through hors/game 13)
        tampered (assoc-in game [:journeys 2 :log 0 :steps 0 :consultation
                                 :hearing :answers "combat"] [[[9104 1]]])]
    (is (= (play/replay game hors/shelves) (play/replay tampered)))
    (is (thrown? ExceptionInfo (play/replay tampered hors/shelves)))
    (is (= (play/through hors/game 21)
           (reduce play/then game (take 8 (drop 13 hors/moves)))))
    (is (= [1 0 4] (get-in (peek (trace/trace game)) [:origins 1 0 4])))
    (let [dir (Files/createTempDirectory "hors" (make-array java.nio.file.attribute.FileAttribute 0))
          path (.resolve dir "game.edn")
          file (.toFile path)]
      (try
        (save/save! file game)
        (is (= game (save/open-game file hors/shelves)))
        (is (thrown? ExceptionInfo (save/open-game file (dissoc hors/shelves :en))))
        (is (= hors/game (play/onward (save/open-game file) (drop 13 hors/moves))))
        (finally (Files/deleteIfExists path) (Files/deleteIfExists dir))))))
