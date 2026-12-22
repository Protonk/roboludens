(ns halfway-check
  (:require [clojure.edn :as edn] [clojure.java.io :as io]
            [ludens.clock :as clock] [ludens.halfway :as h]))
(def root (.getParentFile (io/file *file*)))
(def printed (binding [*command-line-args* nil] (with-out-str (load-file "examples/halfway.clj"))))
(assert (= printed (slurp (io/file root "results.txt"))))
(def dir (if-let [folder (first *command-line-args*)] (io/file folder) (io/file root "run")))
(defn fetch [id] (edn/read-string (slurp (io/file dir (str id ".edn")))))
(assert (= @clock/strip (fetch "tape") (clock/decisions 65536 18432)))

;; A second account. Mark only the disputes and trace the effect of each
;; actual change. The mark at the next chair is toggled iff exactly one
;; of voice and outgoing plug changes. Never ask this clerk to choose a move.
(defn audit [game]
  (let [history (h/replay game)]
    (doseq [[before after log] (map vector history (rest history) (:log game))]
      (let [i (:at log) j (mod (inc i) (count (:votes before)))
            pulse (h/message before i)
            timing (:timing before)
            t (if (keyword? timing) timing (timing i))
            x (h/hearing (h/reader (:old log)) (:card log) t pulse)
            moved? (not= (:old log) (:yes (:reply x)))
            flip #(if (% j) (disj % j) (conj % j))
            expect (cond-> (disj (set (h/objections before)) i)
                     (not= moved? (:output-turned log)) flip)]
        (assert (= (:reader x) (h/reader ((:votes after) i))))
        (assert (= (:arrivals x) (:arrivals log)))
        (assert (= expect (set (h/objections after)))))))
  true)

(defn check-saved [x]
  (cond
    (and (map? x) (:sequence x)) (do (halfway/check-record x) [0 1 (count (:sequence x))])
    (and (map? x) (:log x)) (do (audit x) [1 0 (count (:log x))])
    (coll? x) (reduce #(mapv + %1 (check-saved %2)) [0 0 0] (if (map? x) (vals x) x))
    :else [0 0 0]))
(prn :games-long-records-and-hearings
     (reduce #(mapv + %1 (check-saved (edn/read-string (slurp %2)))) [0 0 0] (.listFiles dir)))

(doseq [id ["left" "right" "turned" "round" "two-silences" "one-space"]]
  (let [lap (fetch (str id "-return"))]
    (assert (= (halfway/walk (:start (fetch id)) 6) (:start lap) (:end lap)))
    (assert (= 196608 (count (:sequence lap))))))
(assert (= (fetch "left") (fetch "right")))
(let [pair (fetch "silence")
      [a b] (map #(get-in pair [% :game]) [:left :right])]
  (assert (and (:stopped a) (:stopped b) (= (:log a) (:log b))))
  (assert (not= (:end a) (:end b)))
  (assert (= (map h/page (h/replay a)) (map h/page (h/replay b)))))
(let [a (h/replay (fetch "joined"))
      b (h/replay (fetch "round"))
      visible #(map (fn [p] (dissoc p :chair :caller)) %)]
  (assert (= 7 (count (take-while true? (map = (visible a) (visible b)))))))
(let [a (get (fetch "pulse-coupled-before") :tail)
      b (get (fetch "pulse-coupled-after") :tail)
      ps (mapv h/replay [a b])]
  (assert (apply = (map #(mapv h/page %) ps)))
  (assert (= [false false false true true true] (mapv = (ps 0) (ps 1)))))
(doseq [[label n] [["usual-usual" 64] ["usual-once" 0] ["once-usual" 0]
                   ["once-once" 64] ["always-usual" 64]]]
  (assert (= n (count (filter #(get-in % [:together :stopped]) (fetch label))))))
(prn :ok)
