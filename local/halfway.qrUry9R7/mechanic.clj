(ns mechanic (:require [clojure.java.io :as io] [clojure.edn :as edn] [ludens.halfway :as h]))
(def root (.getParentFile (io/file *file*)))
(binding [*command-line-args* nil] (with-out-str (load-file "examples/halfway.clj")))
(defn results [rule]
  (vec (for [a halfway/partners b halfway/partners]
         (halfway/meet (assoc a :rule rule) (assoc b :rule rule) :once :usual))))
(defn counts [xs]
  (frequencies
    (for [x xs :let [g (:together x)]]
      [(get-in x [:left :game :stopped]) (get-in x [:right :game :stopped])
       (if (:stopped g) (count (:log g)) :still-playing)])))
(let [direct (results :coupled) uncoupled (results 9)]
  (prn :precommit (counts uncoupled) :coupled (counts direct))
  (doseq [x direct] (h/replay (:together x)))
  (when-let [folder (first *command-line-args*)] (halfway/store! folder "mechanic" direct)))
