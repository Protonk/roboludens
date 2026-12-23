(ns ludens.save
  "Press positions, games and journeys, including earlier editions."
  (:require [ludens.envelope :as envelope]
            [ludens.journey :as journey]
            [ludens.position :as position]
            [ludens.play :as play]))

(defn- check [kind data]
  (case kind
    :position (position/check data)
    :game     (play/replay data)
    :journey  (journey/replay data)
    (throw (ex-info "Unknown kind of record." {:kind kind})))
  data)

(defn reading!
  "Write one whole manuscript from a position to a new text file. Books start at zero."
  [file here book]
  (when-not (#{0 1 2} book)
    (throw (ex-info "Choose book 0, 1 or 2." {:book book})))
  (envelope/write-new! file (nth (position/manuscripts (position/check here)) book)))

(defn write-record!
  "Keep the original entry point for players with older scripts."
  [file kind data]
  (envelope/write-record! file kind data))

(defn save! [file data]
  (let [kind (cond (:route data) :journey (:log data) :game :else :position)]
    (write-record! file kind (check kind data))))

(defn read-record
  "Restore the reader fits missing from first-edition press records."
  [file]
  (let [{:keys [ludens kind data]} (envelope/read-envelope file)]
    [kind (case [ludens kind]
            [1 :position] (position/with-prior-fits data)
            [1 :game] (-> data
                          (update :start position/with-prior-fits)
                          (update :end position/with-prior-fits))
            data)]))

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
