(ns mine
  "Will you hold my place? A move for Robo Ludens, tested at 014862fc.
   From the checkout run ./play /path/to/mine.clj
   For the open games run ./play -i /path/to/mine.clj -r and enter (in-ns 'mine)."
  (:require [ludens.play :as p]
            [ludens.position :as pos]
            [ludens.reader :as r]
            [ludens.trace :as t]))

;; A constructed example. I chose the lines and tried several schedules.
;; With ordinary searches throughout, the last hold misses the two words
;; that would make a difference. The first two searches below have no
;; witnesses. This changes the timing equally in both games.

(def split {:phase :split})
(def search-books {:phase :gang})
(def wait-for-return (assoc search-books :witnesses []))
(def walk (assoc search-books :order :walk))
(def question "YOU WILL HOLD MY PLACE?")
(def start
  (pos/position "savoir jouer.\n\nsavoir jouer."
                (repeat 3 (str question "\n\nat noon."))
                {:next [[0 0] [0 0]]}))

;; Both games pin the two words of the first book's second paragraph.
;; Either direction of rotation now exchanges the other two copies.
;; The only difference supplied is whether A fits B's first reply.
(def opening (p/hold split [0 1 0] 2))
(def choices [opening (assoc opening :skip-fit [0])])
(defn deal [search]
  (p/variants start [split search search split walk split walk] 0 choices))

(def games (deal wait-for-return))
(def settled (mapv #(p/through % 3) games))
(def slow [:clock :players 1 :slow])
(defn together? [pair] (apply = (map :end pair)))
(defn offers [pair stage paragraph]
  (mapv #(get-in % [:log stage :events paragraph :proposal :yes]) pair))

;; At stage 3 compare every field. The two exact readouts are empty.
(let [[a b] (map :end settled)]
  (assert (= [-1 1] (mapv #(get-in % slow) [a b])))
  (assert (= b (assoc-in a slow 1)))
  (assert (every? nil? (:loans a)))
  (assert (every? #(= r/blank-fit (:readout %)) (get-in a [:clock :players])))
  (assert (apply = (map t/trace settled))))

(defn reseat [seat]
  (mapv #(p/then (p/sit-in (:end %) seat (r/reader)) split) settled))

(assert (= [false true] (offers games 0 1) (offers games 3 0) (offers (reseat 0) 0 0)))
(assert (= [false false] (offers (reseat 1) 0 0)))
(assert (together? (reseat 1)))
(assert (nil? (:replies-differ (p/latency games))))
(assert (nil? (:pages-differ (p/latency games))))
(assert (= [[1 7]] (:positions-apart (p/latency games))))
(assert (together? games))

;; A visitor asks for the question containing a particular copy of MY.
;; The visitor consults the trace. Neither neural reader sees it.
(def my-copy [0 0 3])
(defn where [game origin]
  (second (peek (t/follow (t/trace game) origin))))
(defn read-mine [game]
  (get-in (:end game) (into [:books] (take 2 (where game my-copy)))))
(defn keep-question [game book]
  (p/then game (p/hold split [book 0 0] 5)))
(defn keep-mine [game]
  (keep-question game (first (where game my-copy))))
(defn first-lines [game] (mapv first (:books (:end game))))

(def held (mapv keep-mine games))
(def ordinary (deal search-books))
(def asked "WILL YOU HOLD MY PLACE?")
(assert (= [[1 0 3] [0 0 3]] (mapv #(where % my-copy) games)))
(assert (= [[0 0 4] [0 0 4]] (mapv #(where % [0 0 4]) games)))
(assert (= [question asked] (mapv read-mine games)))
(assert (= [[question question asked] [asked question question]] (mapv first-lines held)))
(assert (= 8 (:pages-differ (p/latency held))))
(doseq [book (range 3)]
  (assert (together? (mapv #(keep-question % book) games))))
(assert (= [question asked] (mapv read-mine ordinary)))
(assert (together? (mapv keep-mine ordinary)))

(println "Left fits the first reply. Right skips that fit. Books start at zero.")
(prn :a-second-offer (offers games 0 1))
(prn :b-slow-at-3 (mapv #(get-in (:end %) slow) settled))
(prn :b-next-offer (offers games 3 0))
(prn :replace-a (offers (reseat 0) 0 0) :replace-b (offers (reseat 1) 0 0))
(prn :same-position-at-7 (together? games))
(prn :same-pages-through-7 (nil? (:pages-differ (p/latency games))))
(prn :my-at-7 (mapv #(where % my-copy) games))
(prn :read-mine (mapv read-mine games))
(prn :book-zero-after-hold (mapv #(first (first-lines %)) held))
(prn :same-position-with-ordinary-searches (together? (mapv keep-mine ordinary)))

;; A shorter variation. Keep the very “my” that came with “place”.
(def promises
  (let [here (pos/position "combat savoir."
                           ["Hold my place." "Take my hand." "Keep your word."]
                           {:next [[0 0]]})
        mine [0 0 1]
        pair (p/variants here [split search-books search-books] 0
                         [split (p/hold split mine 1)])
        after (mapv #(p/then % (p/hold split (where % mine) 1)) pair)]
    (assert (together? pair))
    (assert (= [["Hold your place." "Take my hand." "Keep my word."]
                ["Hold my place." "Take my hand." "Keep your word."]]
               (mapv first-lines after)))
    {:before pair :after after}))

(println "\nKeep the very “my” that came with “place”.")
(run! #(prn (first-lines %)) (:after promises))

(comment
  (mapv #(p/view % 3 0) games)
  (mapv #(t/follow (t/trace %) my-copy) games)
  (mapv #(p/view % 7 0) held)
  (mapv #(p/view (keep-mine %) 7 0) ordinary)
  (p/latency (mapv #(p/onward % (take 64 (cycle [walk split]))) held)))

;; Choose the paragraph after the handoff.
;;
;; On a one-word paragraph a split cycles three copies. One of the two
;; “mine” slots receives “mine”. Hold that slot and the other two swap.
;; The three printed words stay exactly as in the unheld game, but the
;; two copies of “mine” have traded identities relative to that game.
;; Do this once per paragraph. Two searches settle every loan. After
;; each choice, later rotations there carry the difference along.
;;
;; The ordinary game fixes all the candidate addresses in advance.
;; Each bit controls a single hold. The later reader can ask for any
;; paragraph and hold the “mine” that began in book zero. The loose “mine”
;; and “yours” must swap, so the resulting pages show which copy was held.

(defn paragraphs [n word]
  (apply str (interpose "\n\n" (repeat n word))))

(defn setup [n]
  (let [here (pos/position (paragraphs n "savoir jouer.")
                           (mapv #(paragraphs n %) ["mine." "mine." "yours."]))
        round [split wait-for-return wait-for-return]
        baseline (p/replay (p/play here (mapcat identity (repeat n round))))
        candidates
        (mapv (fn [i]
                (let [k (* 3 i)
                      books (filter (fn [b]
                                      (= "mine." (get-in (baseline k) [:books b i])
                                                 (get-in (baseline (inc k)) [:books b i])))
                                    (range 3))]
                  (assert (= 1 (count books)))
                  (p/hold split [(first books) i 0] 1)))
              (range n))]
    {:here here :baseline baseline :candidates candidates}))

(defn write-bits [{:keys [here candidates]} bits]
  (assert (= (count bits) (count candidates)))
  (p/play here (mapcat (fn [bit candidate]
                         [(if bit candidate split) wait-for-return wait-for-return])
                       bits candidates)))

(defn ask-for [game paragraph]
  (let [address (where game [0 paragraph 0])
        after (p/then game (p/hold split address 1))]
    (mapv #(nth % paragraph) (:books (:end after)))))

(defn bit-strings [n]
  (if (zero? n)
    [[]]
    (for [prefix (bit-strings (dec n)), bit [false true]]
      (conj prefix bit))))

(defn examine
  "Exhaust all histories for small n. Use setup and write-bits to play just one."
  [n]
  (assert (pos-int? n))
  (let [{:keys [baseline] :as table} (setup n)
        trials (for [bits (bit-strings n)]
                 (let [game (write-bits table bits)]
                   (assert (= baseline (p/replay game)))
                   [bits (mapv #(ask-for game %) (range n))]))
        answers (into {} trials)]
    (assert (= (reduce *' (repeat n 2)) (count answers) (count (distinct (vals answers)))))
    (doseq [i (range n)]
      (let [groups (group-by (fn [[bits _]] (bits i)) answers)]
        (assert (= 2 (count groups)))
        (doseq [group (vals groups)]
          (assert (= 1 (count (distinct (map #(get-in % [1 i]) group))))))
        (assert (= 2 (count (distinct (map #(nth % i) (vals answers))))))))
    (prn :paragraphs n :histories (count answers) :identical-positions-through (dec (count baseline))
         :distinct-answer-lists (count (distinct (vals answers))))
    answers))

(println "\nChoose the paragraph after the handoff.")
(def four (examine 4))

(comment
  (four [true false false false])
  (four [false false false false])
  (def table (setup 8))
  (def left-game (write-bits table [false true false true true false false true]))
  (ask-for left-game 3))
