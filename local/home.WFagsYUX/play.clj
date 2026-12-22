(ns home
  "From the checkout: ./play local/home.WFagsYUX/play.clj [fresh-directory]
   With no directory this only reads. Use ./play -i local/home.WFagsYUX/play.clj -r."
  (:require [clojure.java.io :as io]
            [clojure.edn :as edn]
            [clojure.string :as str]
            [ludens.game :as game]
            [ludens.reader :as r]
            [ludens.fit :as fit]
            [ludens.neurons :as cells]
            [ludens.play :as p]
            [ludens.trace :as t]
            [ludens.save :as save]))

(def root (.getParentFile (io/file *file*)))
(defn include! [file] (load-file (str (io/file root file))))
(binding [*out* (java.io.StringWriter.)] (include! "mine.clj"))
(include! "take.clj")
(def out (first *command-line-args*))
(when out (assert (.mkdir (io/file out)) "Give a fresh directory below an existing parent"))
(defn record! [id data]
  (when out
    (let [file (io/file out (str id ".edn"))]
      (assert (.createNewFile file))
      (spit file (pr-str data))
      (assert (= data (edn/read-string (slurp file))))))
  data)
(defn save! [id game]
  (p/replay game)
  (when out
    (let [file (io/file out (str id ".edn"))]
      (save/save! file game)
      (assert (= game (save/open-game file)))))
  game)
(defn beat [pos] (get-in pos [:clock :beat]))
(defn seat [pos i] (get-in pos [:clock :players i]))
(defn show [label x] (prn label x) x)
(defn bool-int [b] (if b 1 0))
(defn books [g] (mapv :books (p/replay g)))
(defn outcome [g] (get-in g [:end :books 0 0]))
(defn answer [reader cue] (:yes (second (r/listen reader cue :offer))))

;; Visitor. Cross only the query supplied at beat 34, never the logs.
(def pair mine/games)
(def trails (mapv t/trace pair))
(defn cross [here trail]
  (let [loc (second (peek (t/follow trail mine/my-copy)))
        query (get-in here (into [:books] (take 2 loc)))
        g (mine/keep-question (p/play here) (first loc))]
    [{:beat (beat here) :located loc :query query :book-zero (outcome g)} g]))
(def crossed
  (mapv (fn [i]
          (save! (str "original-" i) (pair i))
          (save! (str "ordinary-" i) (mine/ordinary i))
          (mapv (fn [j]
                  (let [[obs g] (cross (:end (pair i)) (trails j))]
                    (save! (str "cross-" i "-" j) g)
                    (assoc obs :position i :trace j :right-copy? (= i j))))
                [0 1])) [0 1]))
(assert (= [[mine/question mine/asked] [mine/question mine/asked]]
           (mapv #(mapv :book-zero %) crossed) (mapv #(mapv :query %) crossed)))
(show :cross (record! "cross" crossed))
(def fixed
  (mapv (fn [b]
          (let [gs (mapv #(mine/keep-question (p/play (:end %)) b) pair)]
            (assert (mine/together? gs))
            (mapv outcome gs))) (range 3)))
(show :fixed-books (record! "fixed" fixed))
(doseq [i [0 1] b (range 3)]
  (save! (str "fixed-" i "-" b) (mine/keep-question (p/play (:end (pair i))) b)))
(doseq [i [0 1]]
  (save! (str "no-hold-" i) (p/then (pair i) mine/split))
  (save! (str "ordinary-claim-" i) (mine/keep-mine (mine/ordinary i)))
  (save! (str "short-before-" i) (get-in mine/promises [:before i]))
  (save! (str "short-after-" i) (get-in mine/promises [:after i]))
  (assert (= 3 (get-in mine/held [i :log 7 :events 0 :move :width])))
  (assert (= [0 0 0] (get-in mine/held [i :log 7 :events 0 :move :starts]))))
;; Use the last different natural yes/no offer, before the book positions
;; separate in the trace. This is a feed-forward actuator with a one-bit
;; delay. It never sees a future stage, an identity, or the opening action.
(defn commission [here]
  (let [[next-pos events] (game/step here mine/split)
        y (get-in events [0 :proposal :yes])
        b (if y 0 1)
        walk (p/play next-pos [mine/walk mine/split mine/walk])
        held (mine/keep-question walk b)]
    [{:arrival (get-in events [0 :beat]) :offer y :book b
      :hold-at (beat (:end walk)) :book-zero (outcome held)} held]))
(def motor
  (mapv (fn [i]
          (let [[slip g] (commission (:end (mine/settled i)))]
            (assert (= (:end g) (:end (mine/held i))))
            (save! (str "commission-" i) g) slip)) [0 1]))
(record! "commission" motor)

;; Offline clock inspection only. visit-through is private, used to see the
;; atomic boundary *inside* a stage without constructing an invalid turn.
(def paths (mapv p/replay pair))
(defn boundary [g path i mid?]
  (if mid?
    (first (#'game/visit-through (path i) (get-in g [:log i :supplies]) 1))
    (path i)))
(def windows ["YOU" "WILL" "HOLD" "MY" "PLACE" "at" "noon"])
(def cuts
  (vec (for [i (range 8) mid? (if (< i 7) [false true] [false])
             :let [ps (mapv #(boundary %1 %2 i mid?) pair paths)]]
         {:stage i :after-paragraph-zero mid? :beat (beat (first ps))
          :equal? (apply = ps)
          :chairs
          (mapv (fn [chair]
                  (let [rs (mapv #(seat % chair) ps)]
                    {:equal? (apply = rs)
                     :votes (mapv r/votes rs)
                     :rhs (mapv #(get-in % [:readout :rhs]) rs)
                     :separating (into {} (for [w windows :let [ys (mapv #(answer % w) rs)]
                                               :when (not (apply = ys))] [w ys]))})) [0 1])})))
(record! "boundaries" cuts)
(assert (= [6 25] (mapv (fn [c] (:beat (last (remove #(get-in % [:chairs c :equal?]) cuts)))) [0 1])))
(assert (= [0 31 34] (mapv :beat (filter :equal? cuts))))
(show :last-unequal (mapv #(select-keys (cuts %) [:stage :beat]) [4 12]))

;; From here on the only inputs to this controller are a seat and a cue.
;; Keep the changed reader. At stage 6 the actuator holds ONE queued bit
;; over a walk. At stage 7 it acts immediately. Nothing consults origins.
(def retain (assoc mine/walk :forget false :order-on :return))
(defn ask [here chair cue]
  (let [[reader vote] (r/listen (seat here chair) cue :offer)
        mark (p/intervene here [[[:clock :players chair] reader]])
        b (bool-int (:yes vote))
        g (if (= 6 (:number here)) (p/then mark mine/walk) mark)
        after (mine/keep-question g b)]
    [{:stage (:number here) :arrival (beat here) :seat chair :cue cue :vote vote
      :hold-at (beat (:end g)) :book b :book-zero (outcome after)} after]))
(defn stop-at [i gs] (mapv #(p/through % i) gs))
(defn skip-second-split [n]
  (p/variants mine/start [mine/split mine/wait-for-return mine/wait-for-return
                          (assoc mine/split :skip-fit [n]) mine/walk mine/split
                          (assoc mine/walk :order-on :return)] 0 mine/choices))
(def arms
  {"six" (stop-at 6 pair)
   "late" pair
   "retain" (mapv #(p/then % retain) (stop-at 6 pair))
   "omit-zero" (skip-second-split 0)
   "omit-one" (skip-second-split 1)})
(defn conduct [arm i stage cue]
  (let [g (get-in arms [arm i]) id (str arm "-" i)
        here ((p/replay g) stage)
        [obs after] (ask here 1 cue)]
    (assert (= (books g) (subvec (books (first pair)) 0 (inc (get-in g [:end :number])))))
    (when (contains? #{"six" "retain"} arm)
      (assert (= (:books (:end after)) (:books (:end (mine/held i)))))
      (assert (= (get-in after [:start :books]) (:books here)))
      (assert (= (:books (p/at (p/replay after) 7)) (:books (:end (pair i))))))
    (save! (str id "-" cue) after)
    (assoc obs :arm arm :trial i)))
(doseq [[arm gs] arms i [0 1]] (save! (str arm "-" i) (gs i)))
(def attempts
  (vec (for [[arm s w] [["six" 6 "at"] ["late" 7 "at"] ["retain" 7 "at"]
                        ["omit-zero" 6 "at"] ["omit-one" 6 "at"] ["omit-one" 6 "t"]]]
         (mapv #(conduct arm % s w) [0 1]))))
(record! "attempts" attempts)
(show :probe (mapv (fn [row] [(:arm (first row)) (:cue (first row))
                               (mapv :book row) (mapv :book-zero row)]) attempts))
(assert (= [[1 0] [1 1] [1 0] [1 1] [0 0] [1 0]] (mapv #(mapv :book %) attempts)))
(doseq [k [0 2]] (assert (= [mine/question mine/asked] (mapv :book-zero (attempts k)))))
(assert (mine/together? (stop-at 4 (arms "omit-zero"))))
(assert (not (mine/together? (stop-at 6 (arms "omit-one")))))
(assert (every? #(= [[1 0 3] [0 0 3]] (mapv (fn [g] (mine/where g mine/my-copy)) %))
                (map arms ["late" "omit-one" "omit-zero" "retain"])))
(def early
  (mapv (fn [i]
          (let [g (nth pair i) pos ((paths i) 2)
                [reader vote] (r/listen (seat pos 0) "YOU" :offer)
                branch (p/intervene pos [[[:clock :players 0] reader]])
                later (p/onward branch (map :supplies (drop 2 (:log g))))
                b (bool-int (:yes vote))
                final (mine/keep-question later b)]
            (save! (str "early-" i) final)
            {:arrival (beat pos) :seat 0 :cue "YOU" :vote vote :book b :hold-at (beat (:end later))
             :same-pages (= (books later) (subvec (books g) 2))
             :at-probe (mine/where (p/through g 2) mine/my-copy)
             :target-after-probe (second (peek (t/follow (t/trace (p/through g 2) later) mine/my-copy)))
             :book-zero (outcome final)})) [0 1]))
(show :early (record! "early" early))

(include! "passenger.clj")
(include! "lever.clj")
(include! "doors.clj")
(include! "birth.clj")
