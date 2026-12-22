(ns hold-my-hand
  "A reply to There and back again. At 4c60c06 run ./play path/to/hold-my-hand.clj
   Optionally append a fresh directory for records. No change to the engine."
  (:require [clojure.java.io :as io]
            [clojure.edn :as edn]
            [ludens.play :as p]
            [ludens.reader :as r]
            [ludens.save :as save]
            [ludens.trace :as t]))

(def room "local/home.WFagsYUX/")
(load-file (str room "take.clj"))
(def search take-my-hand/search-books)
(defn lines [desk] (take-my-hand/lines desk))

;; The player. Set both switches before the first movement. Each order
;; specifies a book, pressure and a span [first word, width]. Count from 0.
(def middle [1 1])
(def right [1 2])
(def left [0 2])
(defn orders [mode seat vote]
  [[0 vote (if (= mode :astra) middle right)]
   [seat true (if vote
                (case mode :account left :verdict right middle)
                middle)]])

;; The equipment. As in the visitor's game only pressure can reverse.
;; The chosen span is set before pressure is applied, even on a release.
(defn act [[book squeeze? [k width]] reversed?]
  (if (not= squeeze? reversed?)
    (p/hold take-my-hand/split [book 0 k] width)
    take-my-hand/split))

(defn perform [{:keys [readers desk]} seat mode first-wire last-wire]
  (let [{:keys [reader vote]} (take-my-hand/my (readers seat))
        [a b] (orders mode seat (:yes vote))
        game (p/play desk [(act a first-wire) search search (act b last-wire)])]
    {:orders [a b] :game game
     :arrival {:beat 10 :to seat :cue "my" :reply vote}
     :after {:desk (:end game) :readers (assoc readers seat reader)}}))

;; A pupil born after the last move. It is given one line, without the
;; teacher, the other books, or a tag saying which history produced it.
;; In this typeface and alphabet, "Ho" raises the hand one letter before
;; "Tak". The low bit after the period separates "place." from "hand.".
(defn pupil [mode line]
  (let [[start receipt] (r/listen (r/reader) line :offer)
        n (:heard receipt)
        end (r/hear start (subs line n))
        hold? (= n 2)
        place? (odd? (:fast end))
        [wish reversal] (case mode
                          :account [hold? (not= hold? place?)]
                          :verdict [false place?]
                          :mark [false place?]
                          :astra [false false])]
    {:arrival {:beat 22 :to :pupil :line line :first-listen receipt}
     :reader end :wish wish :reversed? reversal :grip (not= wish reversal)}))

;; The fresh table is constant. The pupil sets the switch and the wires.
;; The two searches and the mechanics of a fresh opening are supplied.
(defn old-file [id] (str room "run/" id ".edn"))
(def table (:start (save/open-game (old-file "ride-6-0"))))
(defn lesson [{:keys [wish reversed?]}]
  (p/play table [(act [0 wish middle] reversed?) search search]))

;; The examiner. No old events or labels are supplied during either game.
(defn trial [mode seat timing i k]
  (let [stem (str "ride-" k "-" i)
        here (take-my-hand/open-desk (old-file (str stem "-handoff")))
        flipped? (contains? #{7 8} k)
        wires [(and flipped? (not= :early timing)) (and flipped? (= :never timing))]
        {:keys [game] :as play} (apply perform here seat mode wires)
        line (first (lines (:end game)))
        student (pupil mode line)
        demo (lesson student)
        past (save/open-game (old-file stem))
        note (edn/read-string (slurp (old-file (str stem "-receipts"))))
        motion (second (:record note))
        wish (get-in motion [:actor-rehearsal 1 :yes])
        grip (:grip motion)
        frames (t/trace past game)
        route (mapv second (t/follow frames [0 0 1]))
        address [seat 0 1]
        pins (get-in game [:log 3 :events 0 :move :fixed])
        held (and (= address (route 6) (route 7) (get-in game [:log 3 :supplies :hold :at]))
                  (boolean (some #{[seat 1]} pins)))
        same-order (= wish (:wish student))
        same-wire (= flipped? (:reversed? student))
        same-motion (= past demo)]
    (assert (= (:end past) (:desk here)))
    (assert (= flipped? (:slip? motion) (not= wish grip)))
    (assert (= same-motion (= grip (:grip student))))
    (assert (= [10 12 16 20 22] (mapv #(get-in % [:clock :beat]) (p/replay game))))
    (merge play
           {:condition [mode seat timing i k] :source stem :wires wires
            :actual [wish grip] :pupil student :demo demo
            :line line :route (mapv #(first (route %)) [3 4 6 7])
            :home (= [0 0 1] (route 4)) :seat (= address (route 4))
            :all-home (= (:origins (first frames)) (:origins (frames 4)))
            :held held :motion same-motion :wire same-wire
            :pair (and same-order same-wire same-motion)
            :origins (mapv :origins (subvec frames 4))})))

(defn series [mode seat timing rides]
  (vec (for [i [0 1] k rides] (trial mode seat timing i k))))
(defn score [ts]
  (mapv (fn [key] (count (filter key ts))) [:seat :held :wire :motion :pair]))
(defn distinct-by [f ts] (count (distinct (map f ts))))
(def timings [:early :between :never])
(def modes [:astra :mark :verdict :account])
(def conditions
  (vec (concat (for [mode modes chair (if (= mode :astra) [0 1] [0]) timing timings]
                 [mode chair timing [6 7]])
               [[:account 0 :between [1 8]] [:account 0 :between [4 7]]])))
(def runs (mapv #(apply series %) conditions))

(println "Counts out of four. At seat at 12, held at 22, wire, physical opening, full pair.")
(doseq [[condition ts] (map vector conditions runs)]
  (prn condition (score ts)))
(defn ordinary [mode]
  (first (for [[c ts] (map vector conditions runs)
               :when (= c [mode 0 :between [6 7]])] ts)))
(doseq [mode modes]
  (let [ts (ordinary mode)]
    (prn mode (mapv (juxt :actual :line) ts))
    (assert (every? #(and (:held %) (:home %)) ts))))
