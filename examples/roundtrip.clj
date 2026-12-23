(ns roundtrip
  "Run ./play roundtrip. Every hearing in the experiment is available offline."
  (:require [clojure.repl :refer [doc source]]
            [ludens.ferry :as f]
            [ludens.lesson :as lesson]
            [ludens.roundtrip :as r]
            [ludens.envelope :as save]))

(def directory "examples/roundtrip/")
(def qwen (lesson/open-book "examples/lesson/q4.edn"))
(def liquid (lesson/open-book (str directory "liquid.edn")))
(def cards (mapv :instruction (:cards qwen)))
(def outward [:q4 :liquid])
(def inward [:liquid :q4])
(def schools [:private :lend :private-cut :lend-cut])
(def racks
  (let [[kind run] (save/read-record "examples/ferry/first.edn")]
    (assert (= kind :ferry))
    (into {} (for [s schools] [s (get-in run [:runs s :programs 192])]))))
(def archive
  (delay
    (assert (= cards (mapv :instruction (:cards liquid))))
    (merge (r/readings qwen (str directory "q4-back.edn"))
           (r/readings liquid (str directory "liquid-back.edn")))))

(defn deal
  "Take a final rack from the ferry. All histories start empty."
  ([school seat cue] (deal school seat cue outward (set outward)))
  ([school seat cue readers retain]
   (when-not (contains? racks school)
     (throw (ex-info "Unknown ferry school." {:school school})))
   (r/begin readers (cards seat) cue (get-in racks [school seat]) retain)))

(defn then [here & moves] (r/play @archive here moves))
(defn finish [here] (then here :ask))
(defn show [here]
  {:page (r/page here) :wires (:wires here)
   :turns (update-vals (:history here) count) :bill (:bill here)})

(defn pair
  "Two positions immediately before the last call. Use :wire to bypass
   the second reader, :flip to reverse the sign it receives."
  ([start] (pair start :ask))
  ([start middle]
   [(then start :ask middle) (then start :local middle)]))

(defn- digits [t] (get-in t [:log 2 :receipt :bits]))

(defn compare-trips
  "Include every cue. Only an exact first substitution enters the paired
   comparison. Exchange and erasure intervene at the second boundary."
  [start]
  (if-not (f/local (:rack start) (f/inputs (:cue start)))
    {:status :miss}
    (let [[a b] (pair start)
          reader (first (:readers start))]
      (if (not= (first (r/page a)) (first (r/page b)))
        {:status :wrong}
        (let [left (finish a)
              right (finish b)
              fresh (assoc start :retain #{})
              [x y] (mapv finish (pair fresh))
              [u v] (mapv finish (r/exchange a b reader))
              [w z] (mapv finish (pair start :wire))
              silent (then start :mute :ask :ask)
              flipped (then start :ask :flip :ask)
              erased (finish (r/forget a reader))
              last-answer #(-> % :log peek :receipt)
              last-request #(-> % :log peek :question)
              differs (not= (:signal left) (:signal right))]
          (when-not (and (= (r/page a) (r/page b))
                         (= (last-request left) (last-request right))
                         (= (last-answer x) (last-answer y)
                            (last-answer right) (last-answer erased) (last-answer u))
                         (= (last-answer left) (last-answer v) (last-answer silent)))
            (throw (ex-info "A replay control failed." {:start start})))
          {:status :matched
           :four (not= (digits left) (digits right))
           :last differs
           :asked-home (:home left) :local-home (:home right)
           :lost (and differs (:home left))
           :gained (and differs (:home right))
           :wire (not= (:signal w) (:signal z))
           :only-with-reader (and differs (= (:signal w) (:signal z)))
           :middle-reacts (not= (:signal a) (get-in flipped [:log 1 :delivered]))
           :through (not= (:signal left) (:signal flipped))
           :asked-bill (:bill left) :local-bill (:bill right)})))))

(defn survey [school readers]
  (for [seat (range (count cards)) cue (:exam (f/split seat))]
    (assoc (compare-trips (deal school seat cue readers (set readers)))
           :seat seat :cue cue)))

(defn- total [cases]
  (let [fields [:four :last :asked-home :local-home :lost :gained :wire
                :only-with-reader :middle-reacts :through]]
    (merge (frequencies (map :status cases))
           (into {} (for [k fields] [k (count (filter k cases))]))
           (into {} (for [k [:asked-bill :local-bill]]
                      [k (reduce (partial merge-with +) {} (keep k cases))])))))

(defn results []
  (into {} (for [order [outward inward] s schools]
             [[order s] (total (survey s order))])))

(defn verify []
  (= [:roundtrip (results)] (save/read-record (str directory "results.edn"))))

(load-file "examples/roundtrip/writer.clj")

(defn repeats
  "Repeat each journey independently, bypassing the archived replies."
  [hear]
  (vec
   (for [start [here other (deal :lend 55 [4 1] inward (set inward))]
         [retaining moves] [[false [:ask :ask :ask]] [false [:local :ask :ask]]
                            [true [:ask :ask :ask]] [true [:local :ask :ask]]
                            [true [:mute :ask :ask]] [true [:ask :flip :ask]]
                            [true [:ask :wire :ask]]]
         :let [p (if retaining start (assoc start :retain #{}))
               end (r/play hear p moves)]]
     {:start p :moves moves :log (:log end) :wires (:wires end)})))

(defn check-repeats []
  (= [:repeated (repeats @archive)] (save/read-record (str directory "repeated.edn"))))

(defn help []
  (println "Seat 55. Qwen and a local gate gave the same sign. Liquid has replied.")
  (println "  (def hands (pair here))              (mapv show hands)")
  (println "  (mapv (comp show finish) hands)      (mapv (comp show finish) (pair here :flip))")
  (println "  (show (answer here \"1000\"))           (show (answer here \"1011\"))")
  (println "  (verify)                             (check-repeats)")
  (println "  examples/roundtrip/README.md"))
