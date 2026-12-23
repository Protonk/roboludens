(ns ludens.tests
  (:require [clojure.test :refer [deftest is run-tests]]
            [ludens.agnesi-test]
            [ludens.clock :as clock]
            [ludens.concordance-test]
            [ludens.continuation-test]
            [ludens.detector :as detector]
            [ludens.ferry-test]
            [ludens.game :as game]
            [ludens.halfway-test]
            [ludens.journey :as journey]
            [ludens.lending-test]
            [ludens.lesson-test]
            [ludens.neurons-test]
            [ludens.play :as play]
            [ludens.position :as position]
            [ludens.reader :as reader]
            [ludens.roundtrip-test]
            [ludens.save :as save]
            [ludens.table-test]
            [ludens.trace-test]
            [ludens.text :as text])
  (:import [clojure.lang ExceptionInfo]
           [java.nio.file Files FileAlreadyExistsException]))

;; Exercise the public examples without any private manuscripts.
(binding [*out* (java.io.StringWriter.)]
  (load-file "examples/appointment.clj")
  (load-file "examples/catch.clj")
  (load-file "examples/place.clj")
  (load-file "examples/orders.clj")
  (load-file "examples/watch.clj"))

(deftest three-tables
  (let [games nyem/games
        before (mapv :start games)
        without-guest #(update-in % [:clock :players] assoc nyem/seat nil)
        first-call #(get-in % [:log 0 :events 0])
        edited (nyem/deal (play/substitute nyem/brief 2 1 "reste"))]
    (is (apply = (map #(update (without-guest %) :kept dissoc nyem/seat) before)))
    (is (= 3 (count (distinct before))))
    (is (= [[:nyem] [:nyem] [:nyem]] (mapv #(play/hearing % 24 0) games)))
    (is (= [true true false] (mapv #(get-in (first-call %) [:reply :yes]) games)))
    (is (apply = (map #(:proposal (first-call %)) games)))
    (is (= [[:yes] [:yes] [:no]] (mapv #(play/hearing % 24 0) (nyem/deal nyem/clear nyem/clear))))
    (doseq [game edited]
      (is (= "reste" (get-in game [:log 0 :events 2 :substitution :to])))
      (is (= (:end game) (last (play/replay game)))))))

(deftest one-more-turn
  (let [[ordinary held last-word] place/games
        [a b c] place/histories
        question (place/occasions "Will you hold my place?")
        answer (place/occasions "I'll be right back.")
        stages #(mapv (fn [hits] (mapv :stage hits)) %)
        single (play/variants ordinary 56 (mapv #(play/hold nyem/gang [0 0 %] 1) (range 5)))]
    (is (= ordinary place/game))
    (is (not= ordinary last-word))
    (is (= a c))
    (is (= [a b b a a] (mapv play/replay single)))
    (is (= (play/through ordinary 56) (play/through held 56)))
    (let [released (play/through held 57)
          tail (drop (count (:log released)) (:log ordinary))]
      (is (= (play/onward released (map :supplies tail)) held)))
    (is (= [[56] [56 57] [56]] (stages question)))
    (is (= [[80 81 82 83] [] [80 81 82 83]] (stages answer)))
    (doseq [hits [question answer]]
      (is (apply = (map :origins (apply concat hits))))
      (is (= #{0 1 2} (set (map first (:origins (ffirst hits)))))))
    (is (apply = (map #(dissoc (play/at % 57) :books) place/histories)))
    (is (= [0 1 0] (mapv #(get-in (play/view % 62 0) [:appointment 1]) place/games)))
    (is (= [972 971 972] (mapv #(get-in (play/at % 81) [:clock :beat]) place/histories)))))

(deftest the-strip
  (is (= 65536 (count @clock/strip)))
  (is (= 45483 ((frequencies @clock/strip) \H)))
  (is (= "HTTHHTTTHTTTTTHH" (subs @clock/strip 0 16)))
  (is (= "THTTHHTTTTHTTTTTH" (subs @clock/strip (- 65536 17))))
  (is (= {:beat 7 :cursor 11} (clock/advance {:beat 0 :cursor 0} "TH" 7)))
  (is (thrown? ExceptionInfo (clock/decisions 20 2)))
  (is (thrown? ExceptionInfo (clock/decisions -1 64))))

(deftest all-stopping-places
  ;; Each window ends in "ter". Only the final two letters can travel.
  (doseq [[a x] [[1 34] [2 1] [3 0]]
          [b y] [[1 34] [2 1] [3 0]]]
    (let [start (position/position "porter mot." (repeat 3 "at noon.")
                                   {:players [(reader/reader x -1) (reader/reader y -1)]
                                    :tape "T"})
          [after [e]] (game/step start noon/split)
          [plain [f]] (game/step start {:phase :split})
          missed (subvec ["t" "e" "r"] a (max a b))]
      (is (= [a b] (mapv :heard [(:proposal e) (:reply e)])))
      (is (= missed (keep :letter (:arrivals e))))
      (is (= (max 0 (dec (- b a)))
             (count (take-while :letter (:arrivals e)))))
      (is (= f (dissoc e :arrivals)))
      (is (= 4 (get-in after [:clock :cursor])))
      (is (= (get-in after [:clock :players 1]) (get-in plain [:clock :players 1])))
      (when (>= a b) (is (= plain after))))))

(deftest reading-a-whole-letter
  (is (= "𐐤é" (text/tail "a𐐤é" 2)))
  (is (text/precedes? "＊" "𐐤"))
  (is (= ["l'été" "d’être" "Straße" "trois-quarts"]
         (text/cut text/words "l'été, d’être. Straße trois-quarts")))
  (let [p (position/position "haussés pour." (repeat 3 "at noon.")
                             {:players [(reader/reader 32 -1) (reader/reader)]})
        [q [e]] (game/step p (assoc noon/split :skip-fit [0]))]
    (is (= {:beat 2 :letter "é" :offset 0} (peek (:arrivals e))))
    (is (= (:fast (reader/hear (reader/reader 32 -1) "sé"))
           (get-in q [:clock :players 0 :fast])))
    (is (= reader/blank-fit (get-in q [:clock :players 0 :readout])))))

(deftest counting-places
  (let [sentence (text/places "Il n’est pas hors de combat.")
        word (text/places "re\u0302ver")]
    (is (= ["de" "combat" "combat"] (mapv #(get-in sentence [% 5]) [:substitute :book :gap])))
    (is (= ["re" "ver"] (:substitute word)))
    (is (= ["rêver"] (:gap word)))
    (is (= "rêver" (:nfc word)))
    (is (= "U+0302" (get-in word [:code-points 2])))
    (is (= ["U+10428"] (:code-points (text/places "𐐨"))))))

(deftest recurring-differences
  (let [times (mapv play/latency [orders/ordinary orders/both orders/neither])
        kept (noon/through-25 false)]
    (is (= [2 9 27] (mapv :pages-differ times)))
    (is (= [27 24 38] (mapv :pages-reunite times)))
    (is (= [[2 6] [25 nil]] (:pages-apart (play/latency kept))))
    (is (= [[1 nil]] (:positions-apart (play/latency kept))))
    (doseq [games [orders/ordinary orders/both orders/neither kept]]
      (let [{:keys [through pages-apart]} (play/latency games)
            hs (mapv play/replay games)]
        (is (= (for [n (range (inc through)) :when (not (apply = (play/pages hs n)))] n)
               (mapcat (fn [[a b]] (range a (or b (inc through)))) pages-apart)))))
    (let [late (mapv #(play/play (play/at (play/replay %) 23)
                                 (map :supplies (drop 23 (:log %)))) kept)]
      (is (= [[25 nil]] (:pages-apart (play/latency late)))))))

(deftest forget-in-any-order
  (let [receipts (mapv (fn [n] [(reader/features (reader/reader (mod (* 17 n) 256)
                                                             (reader/sign (even? n))))
                                 (reader/sign (odd? (mod n 3)))]) (range 192))
        fitted (reduce #(apply reader/learn %1 %2) (reader/reader) receipts)
        remove-rows (fn [p rows] (reduce #(apply reader/forget %1 %2) p rows))]
    (is (> (get-in fitted [:readout :det]) Long/MAX_VALUE))
    (is (= (reader/reader) (-> fitted
                              (remove-rows (take-nth 2 receipts))
                              (remove-rows (take-nth 2 (rest receipts))))))))

(deftest one-no
  (let [[first-game ordinary last-game] noon/games
        first-event #(get-in % [:log 0 :events 0])
        signal #(mapv (fn [a] (get a :letter (:reply a))) (:arrivals (first-event %)))]
    (is (= [[false "a" "t"] ["a" false "t"] ["a" "t" false]] (mapv signal noon/games)))
    (is (= [[:no "a" "t"] ["a" :no "t"] ["a" "t" :no]]
           (mapv #(play/hearing % 0 0) noon/games)))
    (is (apply = (map #(dissoc (first-event %) :arrivals) noon/games)))
    (is (= [1 -1 1] (mapv #(get-in % [1 :clock :players 1 :slow]) noon/histories)))
    (is (= [0 1 0] (mapv #(get-in % [:log 2 :events 0 :seat]) noon/games)))
    (is (= (:end first-game) (:end last-game)))
    (is (= [:lend :return :lend :wait :outstanding :return]
           (mapv #(get-in % [:events 0 :action]) (:log ordinary))))
    (is (= [0 2 3 5 8 10 13] (mapv #(get-in % [:clock :beat]) (noon/histories 1))))
    (is (= [reader/blank-fit reader/blank-fit]
           (mapv :readout (get-in ordinary [:end :clock :players]))))
    (is (not= (get-in ordinary [:end :clock :players])
              (get-in first-game [:end :clock :players])))))

(deftest watching-the-reply
  (let [seen (mapv #(play/view % 0 0) noon/games)
        answer (fn [v] (first (filter #(contains? % :reply) (:arrivals v))))]
    (is (= [1 -1 1] (mapv (comp :feedback answer) seen)))
    (is (= [1 -1 1] (mapv (comp :slow answer) seen)))
    (is (= [1 2 6] ((juxt :positions-differ :pages-differ :pages-reunite)
                     (play/latency noon/games))))
    (is (= [1 0] (:exchanges-differ (play/latency noon/games))))))

(deftest a-strip-inside-a-sentence
  (let [width (get-in ring/opening [:log 0 :events 0 :move :width])
        words #(mapcat (partial text/cut text/words) (position/manuscripts %))
        histories (play/replay ring/game)]
    (is (every? #(< 0 width (count (text/cut text/words %))) (position/manuscripts ring/start)))
    (is (apply = (map (comp frequencies words) histories)))
    (is (= (play/at histories 2) (:end ring/opening)))))

(deftest at-twelve
  (let [forget (noon/through-25 true)
        keep-it (noon/through-25 false)
        plans #(mapv (fn [game] (mapv :supplies (:log game))) %)
        at-12 #(mapv (fn [h] (play/at h 12)) %)]
    (is (= [115 251] (mapv :fast (get-in noon/start [:clock :players]))))
    (is (= [3 2] ((juxt :distinct-orders :distinct-positions) (:opening noon/study))))
    (is (= (plans keep-it) (mapv #(assoc % 11 {:phase :gang :forget false}) (plans forget))))
    (is (every? #(= {:phase :gang :forget true} (% 11)) (plans forget)))
    (is (every? #(= :return (get-in % [:log 11 :events 0 :action])) (concat forget keep-it)))
    (is (= [1 1 2 2] (noon/distinct-at noon/forgotten 9)))
    (is (apply = (at-12 noon/forgotten)))
    (is (= 2 (count (distinct (at-12 noon/kept)))))
    (doseq [stage (range 6 25)
            :let [a (play/pages noon/forgotten stage) b (play/pages noon/kept stage)]]
      (is (apply = a))
      (is (apply = b))
      (is (= (< stage 15) (= a b))))
    (is (= [-1 -1 -1] (mapv #(get-in % [:log 14 :events 0 :proposal :forecast]) keep-it)))
    (is (= [0 1 0] (mapv #(get-in % [:log 24 :events 0 :proposal :forecast]) keep-it)))
    (let [branches (play/variants (second forget) 11
                                  [{:phase :gang :forget true} {:phase :gang :forget false}])
          times (play/latency branches)]
      (is (= [(second forget) (second keep-it)] branches))
      (is (= [12 15] ((juxt :positions-differ :pages-differ) times)))
      (is (= [14 0] (:offers-differ times)))
      (is (= [false true] (mapv #(get-in (apply play/view % (:offers-differ times))
                                         [:offer :changed]) branches))))
    (is (apply = (map :end forget)))
    (let [a "at noon." b "noon at."]
      (is (= [[a b b] [b b a] [a b b]] (play/pages noon/kept 25))))))

(deftest count-one-input-twice
  (let [tables (mapv noon/at-noon [{} {:twice :bias} {:twice :feedback}])
        kept (mapv #(noon/through-25 % false) tables)
        forgot (mapv #(noon/through-25 % true) tables)
        forecasts (fn [row] (mapv #(get-in % [:log 24 :events 0 :proposal :forecast]) row))
        pages (fn [row] (mapv #(position/manuscripts (:end %)) row))]
    (is (= [[0 1 0] [-1 1 -1] [1 1 1]] (mapv forecasts kept)))
    (is (= (repeat 3 [0 0 0]) (mapv forecasts forgot)))
    (is (apply = (map pages forgot)))
    (is (= (pages (kept 0)) (pages (kept 1))))
    (is (= 2 (count (distinct (pages (kept 0))))))
    (is (= [1 1 2 2] (noon/distinct-at (play/controlled (kept 2)) 25)))
    (let [games (mapv first kept)
          times (play/latency games)]
      (is (= [24 0] (:offers-differ times)))
      (is (= 25 (:pages-differ times))))))

(deftest the-second-word-at-noon
  (let [{a :A b :B} appointment/games
        times (mapv #(play/latency [%1 %2]) a b)
        apart (juxt :forecasts-differ :offers-differ :replies-differ :exchanges-differ :pages-differ)]
    (is (every? nil? (apart (first times))))
    (is (= [[26 0] [38 0] nil [38 0] 39] (apart (second times)) (apart (last times))))
    (doseq [[_ [control changed other]] appointment/histories]
      (is (= (first control) (first changed) (first other)))
      (is (= (mapv :books changed) (mapv :books other)))
      (is (not= (:source (peek changed)) (:source (peek other)))))
    (is (not= (appointment/across :A 39) (appointment/across :B 39)))))

(deftest turning-a-strip
  (let [pages ["In the battle." "We play again." "I saw the clock."]
        start (position/position "combat savoir." pages
                                 {:players [(reader/reader) (reader/reader 255 -1)]
                                  :next [[0 0]] :tape "HT"})
        game (play/play start [{:phase :split :carry true} noon/gang noon/gang])
        [_ sent waiting returned] (play/replay game)]
    (is (= [:yes] (play/hearing game 0 0)))
    (is (= ["We play again." "saw the clock." "I battle the In."] (position/manuscripts sent)))
    (is (= (frequencies (mapcat #(text/cut text/words %) pages))
           (frequencies (mapcat #(text/cut text/words %) (position/manuscripts returned)))))
    (is (= 1 (get-in waiting [:loans 0 :exposed])))
    (is (= [[1 1]] (:next returned)))
    (is (= 12 (get-in returned [:clock :beat])))
    (is (= (:source start) (:french returned)))))

(deftest a-controlled-comparison
  (let [[first-game ordinary last-game] noon/games]
    (is (thrown? ExceptionInfo (play/controlled [ordinary ordinary ordinary])))
    (is (thrown? ExceptionInfo
                 (play/controlled [first-game ordinary (assoc-in last-game [:start :tape] "H")])))
    (is (thrown? ExceptionInfo
                 (play/controlled (assoc-in noon/games [1 :log 3 :supplies :forget] true))))
    (is (thrown? ExceptionInfo
                 (play/replay (assoc-in ordinary [:log 0 :events 0 :arrivals 1 :beat] 9))))
    (is (thrown? ExceptionInfo (play/replay (assoc-in ordinary [:end :number] 0))))
    (is (thrown? ExceptionInfo (game/step noon/start (assoc noon/split :unknown true))))))

(deftest three-by-three
  (let [a "at noon.", b "noon at.", score (detector/bits 2 [a b a])]
    (is (< (abs (- score 0.9182958340544894)) 1e-14))
    (is (= [[a a a] [b a a] [a a a]] noon/stage-2))
    (is (= [[a b a] [a b a] [a b a]] noon/stage-6))
    (is (= {:within [score score score] :across [0.0 0.0 0.0]}
           (detector/readings 2 noon/stage-6)))
    (is (= [score score score] (:across (detector/readings 2 (apply mapv vector noon/stage-6)))))
    (is (= [a b a] (play/at-dates (noon/histories 1) 0 [1 2 3])))
    (is (zero? (detector/bits 1 [a b a])))
    (is (zero? (detector/bits 1 ["a b" "b a b a" "a b a b a b"])))
    (is (= :too-short (detector/bits 32 [a a a])))
    (is (thrown? ExceptionInfo (detector/bits 1 [a a])))
    (is (thrown? ExceptionInfo (detector/readings 2 [[a] [a b a] [a a a]])))))

(deftest journeys
  (is (= ["The clock runsck fast." "The clock runsre fast." "The clock runsck fast."]
         (position/manuscripts watch/start)))
  (is (not= (watch/journeys 0) (watch/journeys 2)))
  (is (thrown? ExceptionInfo (journey/replay
                              (assoc-in (watch/journeys 0) [:log 0 :steps 0 :departure] "Other."))))
  (is (thrown? ExceptionInfo
               (journey/journey "Une page." {:route [:fr :it :en] :early false} watch/translate))))

(deftest the-same-books-and-a-new-clock
  (let [{:keys [whole without-fit fresh] :as rows} (journey/seatings watch/journeys)
        positions (mapcat identity (vals rows))
        players #(get-in % [:clock :players])]
    (is (= 9 (count positions)))
    (is (= (repeat 3 watch/start) fresh))
    (is (apply = (map #(dissoc % :clock :kept) positions)))
    (is (apply = (map #(dissoc (:clock %) :players) positions)))
    (is (= (mapv #(-> % :log peek :position :players) watch/journeys) (mapv players whole)))
    (is (= (mapv #(mapv reader/without-fit (players %)) whole) (mapv players without-fit)))
    (is (= (whole 0) (whole 2)))
    (is (not= (whole 0) (whole 1)))
    (is (thrown? ExceptionInfo
                 (journey/seatings (assoc-in watch/journeys [0 :log 0 :position :players 0 :slow] 0))))
    (let [moves (take 4 (cycle [noon/split noon/gang]))
          games (mapv #(play/play % moves) whole)]
      (is (= 4 (:pages-differ (play/latency games))))
      (is (every? position/check (mapcat play/replay games))))))

(deftest the-translator-repeats-the-departure
  (let [trips (mapv #(journey/journey watch/french % journey/identity-translation) journey/routes)
        steps #(get-in % [:log 0 :steps])]
    (is (every? #(= (:departure %) (:translated %)) (mapcat steps trips)))
    (is (apply = (map #(mapv (fn [leg] (dissoc leg :src :dst)) (steps %)) (take 2 trips))))
    (is (apply = (:whole (journey/seatings trips))))))

(deftest handing-over
  (let [path (Files/createTempDirectory "ludens" (make-array java.nio.file.attribute.FileAttribute 0))
        file (.toFile (.resolve path "handover.edn"))]
    (try
      (doseq [x [(noon/games 1) (place/games 1) (watch/journeys 0) (play/at (noon/histories 1) 4)]]
        (save/save! file x)
        (is (= x (save/open-game file)))
        (is (thrown? FileAlreadyExistsException (save/save! file x)))
        (Files/delete (.toPath file)))
      (let [game (noon/games 1)
            pos (play/at (noon/histories 1) 4)
            tail (subvec (:log game) 4)]
        (save/save! file pos)
        (is (= {:start pos :log tail :end (:end game)}
               (play/play (save/open-game file) (mapv :supplies tail))))
        (spit file " 42" :append true)
        (is (thrown? ExceptionInfo (save/open-game file)))
        (is (thrown? ExceptionInfo (position/check (assoc-in pos [:loans 0 :exposed] 2))))
        (is (thrown? ExceptionInfo (position/check (assoc-in pos [:next 0] [1 0])))))
      (finally
        (Files/deleteIfExists (.toPath file))
        (Files/deleteIfExists path)))))

(defn -main [& _]
  (let [{:keys [fail error]} (run-tests 'ludens.tests 'ludens.agnesi-test 'ludens.continuation-test
                                        'ludens.neurons-test 'ludens.halfway-test 'ludens.lending-test
                                        'ludens.lesson-test 'ludens.ferry-test 'ludens.roundtrip-test
                                        'ludens.concordance-test 'ludens.trace-test 'ludens.table-test)]
    (when (pos? (+ fail error)) (System/exit 1))))
