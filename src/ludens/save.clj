(ns ludens.save
  (:require [clojure.edn :as edn]
            [clojure.java.io :as io]
            [ludens.journey :as journey]
            [ludens.position :as position]
            [ludens.play :as play])
  (:import [java.io PushbackReader StringReader]
           [java.nio.file Files StandardOpenOption]
           [java.security MessageDigest]))

(defn- check [kind data]
  (case kind
    :position (position/check data)
    :game     (play/replay data)
    :journey  (journey/replay data)
    (throw (ex-info "Unknown kind of record." {:kind kind})))
  data)

(defn- header [^String body]
  (let [bytes (.digest (MessageDigest/getInstance "SHA-256") (.getBytes body "UTF-8"))]
    (format ";; SHA-256 %064x\n" (BigInteger. 1 bytes))))

(defn- write-new! [file ^String text]
  (io/make-parents file)
  (Files/write (.toPath (io/file file)) (.getBytes text "UTF-8")
               (into-array StandardOpenOption [StandardOpenOption/CREATE_NEW]))
  file)

(defn reading!
  "Write one whole manuscript from a position to a new text file. Books start at zero."
  [file here book]
  (when-not (#{0 1 2} book)
    (throw (ex-info "Choose book 0, 1 or 2." {:book book})))
  (write-new! file (nth (position/manuscripts (position/check here)) book)))

(defn write-record!
  "Wrap a checked EDN value in the common envelope. Always use a fresh file."
  [file kind data]
  (let [record {:ludens 3 :kind kind :data data}
        body (binding [*print-length* nil *print-level* nil *print-meta* false]
               (prn-str record))]
    (write-new! file (str (header body) body))))

(defn save! [file data]
  (let [kind (cond (:route data) :journey (:log data) :game :else :position)]
    (write-record! file kind (check kind data))))

(defn read-record
  "Verify the envelope. The game that owns the record must check its contents."
  [file]
  (let [text (slurp file :encoding "UTF-8")
        split (inc (.indexOf ^String text "\n"))
        stamped (.startsWith ^String text ";; SHA-256 ")]
    (when (and stamped (not= (subs text 0 split) (header (subs text split))))
      (throw (ex-info "The saved text has changed." {:file file})))
    (with-open [input (PushbackReader. (StringReader. text))]
      (let [{:keys [ludens kind data]} (edn/read input)
            end (Object.)]
        (when-not (and (if stamped (= ludens 3) (#{1 2} ludens))
                       (identical? end (edn/read {:eof end} input)))
          (throw (ex-info "Expected one saved record with its original header." {})))
        [kind (case [ludens kind]
                [1 :position] (position/with-prior-fits data)
                [1 :game] (-> data
                              (update :start position/with-prior-fits)
                              (update :end position/with-prior-fits))
                data)]))))

(defn open-game
  "Read a position, game or journey. Supply shelves to check the consultations too."
  ([file] (apply check (read-record file)))
  ([file shelves]
   (let [[kind data] (read-record file)]
     (case kind
       :game (play/replay data shelves)
       :journey (journey/replay data shelves)
       (throw (ex-info "Choose a journey or a game with journeys." {:kind kind})))
     data)))
