(ns ludens.save
  (:require [clojure.edn :as edn]
            [clojure.java.io :as io]
            [ludens.journey :as journey]
            [ludens.position :as position]
            [ludens.play :as play])
  (:import [java.io PushbackReader]
           [java.nio.file Files StandardOpenOption]))

(defn- check [kind data]
  (case kind
    :position (position/check data)
    :game     (play/replay data)
    :journey  (journey/replay data)
    (throw (ex-info "Unknown kind of record." {:kind kind})))
  data)

(defn save! [file data]
  (let [kind (cond (:route data) :journey (:log data) :game :else :position)
        record {:ludens 2 :kind kind :data (check kind data)}
        text (binding [*print-length* nil *print-level* nil *print-meta* false]
               (prn-str record))]
    (io/make-parents file)
    (Files/write (.toPath (io/file file)) (.getBytes text "UTF-8")
                 (into-array StandardOpenOption [StandardOpenOption/CREATE_NEW]))
    file))

(defn open-game [file]
  (with-open [input (PushbackReader. (io/reader file :encoding "UTF-8"))]
    (let [{:keys [ludens kind data]} (edn/read input)
          end (Object.)]
      (when-not (and (#{1 2} ludens) (identical? end (edn/read {:eof end} input)))
        (throw (ex-info "Expected one version 1 or 2 record." {})))
      (check kind (case [ludens kind]
                    [1 :position] (position/with-prior-fits data)
                    [1 :game] (-> data
                                  (update :start position/with-prior-fits)
                                  (update :end position/with-prior-fits))
                    data)))))
