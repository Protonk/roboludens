(ns ludens.tests
  (:require [clojure.java.io :as io]
            [clojure.string :as str]
            [clojure.test :as t]))

(defn- suites []
  (sort (for [file (file-seq (io/file "test/ludens"))
              :let [[_ path] (re-matches #"test/ludens/(.+)_test\.clj" (.getPath file))]
              :when path]
          (-> path (str/replace "/" ".") (str/replace "_" "-")))))

(defn -main [& names]
  (let [all (suites)
        wanted (or (seq names) all)]
    (when-not (and (seq wanted) (every? (set all) wanted))
      (binding [*out* *err*] (println "Usage: ./play test [" (str/join " " all) "]"))
      (System/exit 2))
    ;; Some examples interpret the first argument as a path to a manuscript.
    (let [targets (mapv #(symbol (str "ludens." % "-test")) (distinct wanted))]
      (binding [*command-line-args* nil]
        (run! require targets)
        (when-not (t/successful? (apply t/run-tests targets))
          (System/exit 1))))))
