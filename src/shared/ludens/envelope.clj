(ns ludens.envelope
  "The file format shared by the games. Each game checks its own contents."
  (:require [clojure.edn :as edn]
            [clojure.java.io :as io])
  (:import [java.io PushbackReader StringReader]
           [java.nio.file Files StandardOpenOption]
           [java.security MessageDigest]))

(defn- header [^String body]
  (let [bytes (.digest (MessageDigest/getInstance "SHA-256") (.getBytes body "UTF-8"))]
    (format ";; SHA-256 %064x\n" (BigInteger. 1 bytes))))

(defn write-new! [file ^String text]
  (io/make-parents file)
  (Files/write (.toPath (io/file file)) (.getBytes text "UTF-8")
               (into-array StandardOpenOption [StandardOpenOption/CREATE_NEW]))
  file)

(defn write-record!
  "Wrap a checked EDN value in the common envelope. Always use a fresh file."
  [file kind data]
  (let [record {:ludens 3 :kind kind :data data}
        body (binding [*print-length* nil *print-level* nil *print-meta* false]
               (prn-str record))]
    (write-new! file (str (header body) body))))

(defn read-envelope
  "Verify the envelope. The game that owns the record must check its contents."
  [file]
  (let [text (slurp file :encoding "UTF-8")
        split (inc (.indexOf ^String text "\n"))
        stamped (.startsWith ^String text ";; SHA-256 ")]
    (when (and stamped (not= (subs text 0 split) (header (subs text split))))
      (throw (ex-info "The saved text has changed." {:file file})))
    (with-open [input (PushbackReader. (StringReader. text))]
      (let [{:keys [ludens] :as envelope} (edn/read input)
            end (Object.)]
        (when-not (and (if stamped (= ludens 3) (#{1 2} ludens))
                       (identical? end (edn/read {:eof end} input)))
          (throw (ex-info "Expected one saved record with its original header." {})))
        envelope))))

(defn read-record [file]
  (let [{:keys [kind data]} (read-envelope file)]
    [kind data]))
