(ns lending
  (:require [clojure.repl :refer [source doc]]
            [ludens.lending :as l :refer [start educate inspect transfer hand ask exchange]]
            [ludens.agnesi :as w]
            [ludens.envelope :as save]))

(def schools [:alone :whole :fixed :pairs :odd :singles])

(defn cohort [seed school passes]
  (:end (educate (start seed 6) school passes)))

(defn mean [xs] (/ (reduce + xs) (count xs)))

(defn scores [school classes]
  (mapv (fn [p]
          (assoc (inspect p)
                 :loan (when (seq (l/schedules school)) (transfer p (l/schedules school)))
                 :whole (transfer p [15])
                 :pairs (transfer p (l/schedules :pairs))
                 :single (transfer p [1 2 4 8])))
        classes))

(defn study [seeds passes]
  (into (array-map)
        (for [s schools :let [classes (mapv #(cohort % s passes) seeds)]]
          [s (scores s classes)])))

(defn report [study]
  (doseq [school schools :let [rows (study school)]]
    (prn school (into {} (for [k (keys (first rows)) :when (some? (get (first rows) k))]
                           [k (double (mean (map k rows)))])))))

(defn twins
  "Hold the left traveller fixed, vary just the right traveller's opening."
  [class i j pulse bridge old]
  (mapv #(hand ((:seats class) i) ((:seats class) j)
               pulse bridge [old %] 15) [3 -3]))

(defn answers [hands mask]
  (mapv #(first (:answer (l/ask (:end %) mask))) hands))

(defn inquiry
  "A question to the left traveller about the right. Require both players
   home in both histories. Each question starts again at that same hand."
  [hands]
  (if (every? true? (mapcat :home hands))
    (let [different? (fn [m] (apply not= (answers hands m)))]
      {:eligible 1 :none (if (different? 0) 1 0)
       :first (if (different? 1) 1 0)
       :any (if (some different? [1 2 4 8]) 1 0)
       :all (if (different? 15) 1 0)})
    {:eligible 0}))

(defn questions [classes]
  (reduce (partial merge-with +) {:count 0}
          (for [p classes
                i (range (count (:seats p))) j (range (count (:seats p))) :when (not= i j)
                pulse [9 -9 25 -25] c [-4 4] x [3 -3]]
            (assoc (inquiry (twins p i j pulse c x)) :count 1))))

(defn panel [seeds]
  (let [rows (study seeds 1024)
        whole (mapv #(cohort % :whole 1024) seeds)
        differences (fn [k] (mapv #(- (k %1) (k %2)) (:whole rows) (:alone rows)))
        strangers (for [a whole b whole :when (not= (:seed a) (:seed b))]
                    (transfer a [15] b))]
    {:seeds (vec seeds) :passes 1024 :scores rows
     :change (into {} (for [k [:distinct :wire :whole]
                             :let [ds (differences k)]]
                         [k {:mean (mean ds) :by-sign (frequencies (map #(compare % 0) ds))}]))
     :perfect (count (filter #(= 1 (:whole %)) (:whole rows)))
     :foreign {:mean (mean strangers) :counts (frequencies strangers)}
     :question (questions whole)}))

(defn reproduce []
  {:first (study (range 32) 128)
   :long (panel (range 32))
   :repeat (panel (range 32 64))})

(defn- saved [kind file]
  (let [[actual data] (save/read-record (str "examples/lending/" file ".edn"))]
    (when-not (= actual kind)
      (throw (ex-info "Wrong record." {:file file :kind actual})))
    data))

(def here (saved :lending "home"))

(defn verify []
  (and (= here (twins (cohort 0 :whole 1024) 0 2 9 -4 3))
       (= (saved :lending-results "results") (reproduce))))

(defn help []
  (println "Both are home. Give back none, all, or just the first switch.")
  (println "  (answers here 0)      (answers here 15)       (answers here 1)")
  (println "  (def live (:end (first here)))                (ask live 1)")
  (println "  (def run (educate (start 0 6) :whole 128))    (inspect (:end run))")
  (println "  (l/replay run 12)     (source l/offer)        examples/lending/README.md"))
