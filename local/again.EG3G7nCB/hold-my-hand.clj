(ns hold-my-hand
  "A reply to There and back again. At 4c60c06 run ./play path/to/hold-my-hand.clj
   Optionally append a fresh directory for records. No change to the engine."
  (:require [clojure.java.io :as io]
            [clojure.edn :as edn]
            [ludens.play :as p]
            [ludens.position :as pos]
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
  [[0 vote (case mode :astra middle :mirror left right)]
   [seat true (if vote
                (case mode :account left (:verdict :mirror) right middle)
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
    {:orders [{:beat 10 :set a} {:beat 20 :set b}] :game game
     :arrival {:beat 10 :to seat :cue "my" :reply vote}
     :after {:desk (:end game) :readers (assoc readers seat reader)}}))

;; A pupil born after the last move. It is given one line, without the
;; teacher, the other books, or a tag saying which history produced it.
;; With these spellings, "Ho" raises the hand one letter before
;; "Tak". The low bit after the period separates "place." from "hand.".
(defn pupil [mode line]
  (let [[start receipt] (r/listen (r/reader) line :offer)
        n (:heard receipt)
        end (r/hear start (subs line n))
        hold? (= n 2)
        place? (odd? (:fast end))
        [wish reversal] (case mode
                          :account [hold? (not= hold? place?)]
                          :mirror [place? (not= hold? place?)]
                          :verdict [false place?]
                          :mark [false place?]
                          :astra [false false])]
    {:arrival {:beat 22 :to :pupil :line line :first-listen receipt}
     :reader end :wish wish :reversed? reversal :grip (not= wish reversal)}))

;; The fresh table is constant. The pupil sets the switch and the wires.
;; The two searches and the mechanics of a fresh opening are supplied.
(defn old-file [id] (str room "run/" id ".edn"))
(def table (pos/position "combat savoir."
                         ["Hold my place." "Take my hand." "Keep your word."]
                         {:next [[0 0]]}))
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
        held (and (= address (route 6) (route 7))
                  (boolean (some #{[seat 1]} pins)))
        strict (and held (= address (get-in game [:log 3 :supplies :hold :at])))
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
            :held held :strict strict :motion same-motion :wire same-wire
            :pair (and same-order same-wire same-motion)
            :origins (mapv :origins (subvec frames 4))})))

(defn series [mode seat timing rides]
  (vec (for [i [0 1] k rides] (trial mode seat timing i k))))
(defn score [ts]
  (mapv (fn [key] (count (filter key ts))) [:seat :held :strict :wire :motion :pair]))
(defn distinct-by [f ts] (count (distinct (map f ts))))
(def timings [:early :between :never])
(def modes [:astra :mark :verdict :account :mirror])
(def conditions
  (vec (concat (for [mode modes chair (if (= mode :astra) [0 1] [0]) timing timings]
                 [mode chair timing [6 7]])
               (for [mode [:account :mirror] rides [[1 8] [4 7]]] [mode 0 :between rides]))))
(def runs (mapv #(apply series %) conditions))

(println "Counts out of four. At seat at 12, pinned at 22, pin starts on my, wire, opening replayed, full pair.")
(doseq [[condition ts] (map vector conditions runs)]
  (prn condition (score ts)))
(defn ordinary [mode]
  (first (for [[c ts] (map vector conditions runs)
               :when (= c [mode 0 :between [6 7]])] ts)))
(doseq [mode modes]
  (let [ts (ordinary mode)]
    (prn mode (mapv (juxt :actual :line) ts))
    (assert (every? #(and (:held %) (:home %)) ts))))

;; A check on the first examiner. A two-word grip can pin its second word.
(assert (= [4 4 2 4 4 4] (score (ordinary :account))))
(assert (= [4 4 4 4 4 4] (score (ordinary :mirror))))
(assert (= [4 4 4 4 2 2] (score (ordinary :verdict))))
(assert (= [4 4 4 2 4 2] (score (ordinary :mark))))
(assert (= [4 4 4 2 2 1] (score (ordinary :astra))))
(doseq [[[mode chair when-repaired rides] ts] (map vector conditions runs)]
  (when (= mode :astra)
    (assert (= (if (= when-repaired :early) 2 4) (count (filter :seat ts))))
    (assert (= (if (= when-repaired :between) 4 2) (count (filter :strict ts))))
    (when (zero? chair) (assert (every? #(= (:seat %) (:all-home %)) ts))))
  (when (and (= when-repaired :between) (#{:account :mirror} mode))
    (assert (every? #(and (:pair %) (:held %)) ts))))
(defn end-key [x] [(get-in x [:game :end]) (peek (:origins x))])
(assert (= [1 2 2 4 4] (mapv #(distinct-by end-key (ordinary %)) modes)))
;; In the verdict, both directions of the same error coalesce even under
;; the examiner's nine labels. The extra readers and logs are put away.
(doseq [[_ ts] (group-by #(apply not= (:actual %)) (ordinary :verdict))]
  (assert (= 2 (distinct-by :actual ts)))
  (assert (= 1 (distinct-by end-key ts))))

;; Exchange the two alphabets. Each equal line has identical books,
;; internal machine state and nine origins. In a reversal it describes
;; the opposite order AND the opposite opening movement.
(def pairs
  (mapv (fn [x]
          (let [y (first (filter #(= (:line x) (:line %)) (ordinary :mirror)))]
            (assert (= (end-key x) (end-key y)))
            (assert (= (:actual x) (vec (reverse (:actual y)))))
            [(:line x) (:actual x) (:actual y)]))
        (ordinary :account)))
(prn :same-ends-across-alphabets pairs)

;; The dictionary is withheld. An older operator is known to have asked
;; for release. The pupil hears book 0, a single space, and a constant
;; "yes". The examiner can move that pulse one byte earlier or omit it.
(defn teach [line pulse]
  (let [p (r/hear (r/reader) line)
        q (cond-> p (= pulse :before) (r/observe true))
        s (r/hear q " ")
        u (cond-> s (= pulse :after) (r/observe true))]
    {:arrivals (cond-> [[:lesson 0 line]]
                 (= pulse :before) (conj [:lesson 1 true])
                 true (conj [:lesson 2 " "])
                 (= pulse :after) (conj [:lesson 3 true]))
     :after-period (r/votes p) :after-space (r/votes s) :reader u}))

;; The same reader continues. Neither convention nor any previous event
;; is an input to the examination. The usual yes/no selects the dictionary.
(defn read-next [reader line]
  (let [[start receipt] (r/listen reader line :offer)
        end (r/hear start (subs line (:heard receipt)))
        verb (= 2 (:heard receipt))
        noun (odd? (:fast end))
        [wish grip] (if (:yes receipt) [noun verb] [verb noun])]
    {:arrival [:exam 0 line] :vote receipt :reader end
     :wish wish :grip grip :reversed? (not= wish grip)}))

(defn silent [mode]
  (first (for [[c ts] (map vector conditions runs)
               :when (= c [mode 0 :between [1 8]])] ts)))

(defn exam [school example pulse target]
  (let [sample (nth (silent school) example)
        teaching (teach (:line sample) pulse)
        answer (read-next (:reader teaching) (:line target))
        demo (lesson answer)
        original (save/open-game (old-file (:source target)))
        [order motion] (:actual target)]
    (assert (= false (first (:actual sample))))
    {:school school :teacher (first (:condition target))
     :example (:source sample) :exam (:source target)
     :teaching teaching :answer answer :demo demo
     :wire (= (not= order motion) (:reversed? answer))
     :right (and (= (:actual target) [(:wish answer) (:grip answer)])
                 (= demo original))}))

(def classes
  (mapv (fn [[ex pulse switch?]]
          (vec (for [school [:account :mirror]
                     :let [other ({:account :mirror :mirror :account} school)]
                     target (ordinary (if switch? other school))]
                 (exam school ex pulse target))))
        [[0 :after false] [1 :none false] [1 :before false]
         [1 :after false] [1 :after true]]))
(defn marks [ts]
  [(count (filter :wire ts)) (count (filter :right ts))
   (count (filter #(and (= "ride-7-1" (:exam %)) (:right %)) ts))])
(prn :wire-of-8 :both-of-8 :opposite-miss-of-2 (mapv marks classes))
(assert (= [[8 6 1] [8 6 1] [8 6 1] [8 8 2] [8 4 0]] (mapv marks classes)))

;; Keep a separate continuation for every performance, even identical
;; desks. Files in this directory are never consulted by either player.
(defn put! [dir name data]
  (let [file (io/file dir (str name ".edn"))]
    (assert (.createNewFile file))
    (spit file (pr-str data))
    (assert (= data (edn/read-string (slurp file))))))
(defn store! [dir name game]
  (let [file (io/file dir (str name ".edn"))]
    (save/save! file game)
    (assert (= game (save/open-game file)))))
(defn preserve! [dir]
  (assert (.mkdir (io/file dir)) "Please use a fresh directory")
  (let [trials (vec (mapcat identity runs))
        exams (vec (mapcat identity classes))]
    (doseq [[i x] (map-indexed vector trials)]
      (store! dir (str "return-" i) (:game x))
      (store! dir (str "copy-" i) (:demo x)))
    (doseq [[i x] (map-indexed vector exams)]
      (store! dir (str "pupil-" i) (:demo x)))
    (put! dir "returns" (mapv #(dissoc % :game :demo) trials))
    (put! dir "school" (mapv #(dissoc % :demo) exams))
    (doseq [mode [:account :mirror]
            :let [x (first (filter #(= "Take my place." (:line %)) (ordinary mode)))]]
      (store! dir (name mode) (get-in x [:game :end])))))
(when-let [dir (first *command-line-args*)] (preserve! dir))
