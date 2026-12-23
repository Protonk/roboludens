(ns ludens.architecture-test
  (:require [clojure.edn :as edn]
            [clojure.java.io :as io]
            [clojure.string :as str]
            [clojure.test :refer [deftest is testing]]))

(defn- declaration [file]
  (with-open [r (java.io.PushbackReader. (io/reader file))]
    (edn/read r)))

(deftest independent-games
  (let [roots (:paths (edn/read-string (slurp "deps.edn")))
        sources (for [root roots, f (file-seq (io/file root))
                      :when (str/ends-with? (.getName f) ".clj")]
                  [root (declaration f)])
        owner (into {} (for [[root [_ n]] sources] [n root]))]
    (is (= (set roots) (set (map str (filter #(.isDirectory %) (.listFiles (io/file "src"))))))
        "The CLI and the offline launcher need the same source roots.")
    (is (= (count sources) (count owner)) "Two files cannot supply the same namespace.")
    (doseq [[root [_ n & clauses]] sources
            dep (tree-seq coll? seq clauses)
            :when (and (symbol? dep) (str/starts-with? (str dep) "ludens."))]
      (testing (str n " requires " dep)
        (is (contains? (set [root "src/shared"]) (owner dep)))))))
