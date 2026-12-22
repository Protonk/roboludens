(ns check-home
  "Reopen the records in another JVM. The trial runs using just hand.edn."
  (:require [clojure.java.io :as io] [clojure.edn :as edn]
            [ludens.save :as save] [ludens.play :as p]
            [ludens.position :as pos] [ludens.trace :as t]))
(def root (.getParentFile (io/file *file*)))
(load-file (str (io/file root "take.clj")))
(def folder (or (first *command-line-args*) (str (io/file root "run"))))
(defn file [name] (io/file folder (str name ".edn")))
(defn fetch [name] (edn/read-string (slurp (file name))))
(def hand (fetch "hand"))
(assert (= #{:desk :readers} (set (keys hand))))
(pos/check (:desk hand))
(def blind
  (with-redefs [t/trace (fn [& _] (throw (Exception. "No trace.")))
                t/follow (fn [& _] (throw (Exception. "No copy labels.")))
                p/replay (fn [& _] (throw (Exception. "No replay.")))]
    (vec (for [seat [0 1] toggle [false true]]
           (take-my-hand/test-and-hold hand seat (take-my-hand/apparatus toggle))))))
(prn :without-log (mapv :plan blind))
(assert (= hand (fetch "ride-6-0-handoff") (fetch "ride-7-0-handoff")))
(doseq [[i trial] (map-indexed vector blind)]
  (let [k (if (odd? i) 7 6) chair (quot i 2)
        prefix (save/open-game (file (str "ride-" k "-0")))
        suffix (p/play (:desk hand) (:moves trial))
        path (t/follow (t/trace prefix suffix) [0 0 1])
        grip (get-in suffix [:log 3 :supplies :hold :at])]
    (assert (= grip (second (nth path 6)) (second (last path))))
    (assert (= suffix (save/open-game (file (str "test-0-" chair "-" k "-true")))))))
(let [files (filter #(.isFile %) (file-seq (io/file folder)))
      saved (filter #(.startsWith (slurp %) ";; SHA-256") files)]
  (doseq [f saved] (save/open-game f))
  (prn :records (count files) :reopened (count saved)))
