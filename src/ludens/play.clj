(ns ludens.play
  (:require [ludens.game :refer [step]]
            [ludens.position :as position]))

(defn play [start moves]
  (loop [here (position/check start), moves (seq moves), log []]
    (if moves
      (let [move (first moves)
            move (cond-> move (sequential? (:witnesses move)) (update :witnesses vec))
            [there events] (step here move)]
        (recur there (next moves) (conj log {:supplies move :events events})))
      {:start start :log log :end here})))

(defn replay
  "Check every receipt and the exit. Keep even visually identical positions."
  [{:keys [start log end]}]
  (when-not (vector? log)
    (throw (ex-info "Missing stage log." {})))
  (let [positions
        (reduce (fn [positions {:keys [supplies events]}]
                  (let [here (peek positions)
                        [there actual] (step here supplies)]
                    (when-not (= actual events)
                      (throw (ex-info "The events disagree." {:stage (:number here)})))
                    (conj positions there)))
                [(position/check start)] log)]
    (when-not (= end (peek positions))
      (throw (ex-info "The exit disagrees with the replay." {})))
    positions))

(defn at [positions stage]
  (let [i (- stage (:number (first positions)))]
    (or (get positions i)
        (throw (ex-info "Choose a stage in this game." {:stage stage})))))

(defn- check-openings [openings]
  (let [changes (mapv :alter-echo openings)
        n (ffirst (first changes))]
    (when-not (and (= 3 (count openings)) (nat-int? n)
                   (= changes [[[n :reply-first]] nil [[n :reply-last]]])
                   (apply = (map #(dissoc % :alter-echo) openings))
                   (= :split (:phase (second openings))) (:echo (second openings)))
      (throw (ex-info "Move one reply first and last around an ordinary hearing." {})))
    n))

(defn trial [start openings tail]
  (check-openings openings)
  (mapv #(play start (cons % tail)) openings))

(defn pages [histories stage]
  (mapv #(position/manuscripts (at % stage)) histories))

(defn at-dates [positions book stages]
  (mapv #(nth (position/manuscripts (at positions %)) book) stages))

(defn hearing [game stage paragraph]
  (let [index (- stage (get-in game [:start :number]))
        event (get-in game [:log index :events paragraph])]
    (when-not event
      (throw (ex-info "Choose a recorded visit." {:stage stage :paragraph paragraph})))
    (mapv (fn [{:keys [letter reply]}] (or letter (if reply :yes :no)))
          (or (:arrivals event)
              (when (:reply event) [{:reply (get-in event [:reply :yes])}])))))

(defn comparison
  "Replay all three games, including attempts that delivered the same reply in the same place."
  [games]
  (let [plans (mapv #(mapv :supplies (:log %)) games)
        paragraph (check-openings (mapv first plans))
        stage (get-in (first games) [:start :number])]
    (when-not (and (apply = (map :start games)) (apply = (map rest plans)))
      (throw (ex-info "The starts or subsequent instructions differ." {})))
    (let [histories (mapv replay games)
          events (mapv #(get-in % [:log 0 :events paragraph]) games)]
      {:opening {:stage stage :paragraph paragraph
                 :requested [:reply-first :ordinary :reply-last]
                 :action (:action (first events))
                 :heard (mapv #(hearing % stage paragraph) games)
                 :distinct-orders (count (distinct (keep :arrivals events)))
                 :distinct-positions (count (distinct (map second histories)))}
       :histories histories})))

(defn controlled
  "Just the histories of a comparison. Use comparison to see which deliveries coincided."
  [games]
  (:histories (comparison games)))
