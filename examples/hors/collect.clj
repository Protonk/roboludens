(ns collect
  (:require [clojure.edn :as edn]
            [clojure.java.io :as io]
            [ludens.concordance :as c])
  (:import [java.nio.file Files]
           [java.security MessageDigest]))

(load-file "examples/hors/questions.clj")

;; ./play examples/hors/collect.clj DIRECTORY [--fetch]
(def catalogue (edn/read-string (slurp "examples/hors/books.edn" :encoding "UTF-8")))
(def directory (or (first *command-line-args*) "local/hors"))

(defn book [[id title expected]]
  (let [file (io/file directory (str id ".txt"))
        url (format (:url catalogue) id id)]
    (when (and (= "--fetch" (second *command-line-args*)) (not (.exists file)))
      (io/make-parents file)
      (with-open [stream (io/input-stream url)]
        (io/copy stream file)))
    (let [bytes (Files/readAllBytes (.toPath file))
          digest (.digest (MessageDigest/getInstance "SHA-256") bytes)
          actual (format "%064x" (BigInteger. 1 digest))
          [_ body] (re-find #"(?ms)^\*\*\* START OF [^\n]*\n(.*?)^\*\*\* END OF "
                            (String. bytes "UTF-8"))]
      (when-not (and body (= expected actual))
        (throw (ex-info "Check this edition." {:title title :url url :sha256 actual})))
      [id body])))

(doseq [[shelf books] (:books catalogue)]
  (let [table (c/index questions/cues (map book books))
        editions (into (sorted-map) (map (juxt first last) books))]
    (prn shelf (reduce + (vals (:sizes table))))
    (with-open [writer (io/writer (io/file directory (str (name shelf) ".edn")) :encoding "UTF-8")]
      (binding [*out* writer]
        (println "{:shelf" shelf ":editions" (pr-str editions))
        (println " :sizes" (pr-str (:sizes table)))
        (println " :matches {")
        (doseq [cue questions/cues]
          (prn cue (into (sorted-map) (get-in table [:matches cue]))))
        (println "}}")))))
