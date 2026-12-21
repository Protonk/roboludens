(ns noon
  (:require [ludens.detector :refer [bits readings]]
            [ludens.play :refer [at at-dates comparison controlled hearing hold intervene latency
                                onward pages play sit-in substitute then through trial variants view]]
            [ludens.position :refer [manuscripts position]]
            [ludens.reader :refer [reader]]
            [ludens.save :refer [open-game reading! save!]]
            [ludens.text :refer [places]]))

;; These two readers met at “combat” in a longer game.
(defn at-noon [options]
  (position "combat savoir."
            ["at noon." "at noon." "at noon."]
            {:players [(reader 115 -1 options) (reader 251 1 options)]
             :next    [[0 1]]}))

(def start (at-noon {}))

(def split {:phase :split :echo true})
(def gang  {:phase :gang :order :walk})

(def openings
  [(assoc split :alter-echo [[0 :reply-first]])
   split
   (assoc split :alter-echo [[0 :reply-last]])])

(def games (trial start openings [gang split gang split gang]))
(def study (comparison games))
(def histories (:histories study))
(def stage-2 (pages histories 2))
(def stage-6 (pages histories 6))

(let [opening (:opening study)]
  (prn (:requested opening))
  (prn (:heard opening))
  (prn (dissoc opening :requested :heard)))
(doseq [[stage rows] [[2 stage-2] [6 stage-6]]]
  (println "Stage" stage)
  (run! prn rows)
  (prn :bigrams (readings 2 rows)))

;; Nobody takes an order at twelve.
(defn through-25
  ([forget?] (through-25 start forget?))
  ([table forget?]
   (trial table openings
          (for [stage (range 2 26)]
            (cond
              (odd? stage) split
              (= stage 12) {:phase :gang :forget forget?}
              :else gang)))))

(def forgotten (controlled (through-25 true)))
(def kept      (controlled (through-25 false)))

(defn distinct-at [histories stage]
  (let [here (mapv #(at % stage) histories)
        players #(get-in % [:clock :players])
        how-many (fn [f] (count (distinct (map f here))))]
    [(how-many manuscripts)
     (how-many #(mapv (juxt :fast :slow) (players %)))
     (how-many #(mapv :readout (players %)))
     (how-many identity)]))

(println "Distinct arrangements, fast and slow states, fits, positions")
(println "Stage  Forget at 12   Keep at 12     Same pages in both?")
(doseq [stage [6 9 12 14 15 24 25]]
  (printf "%5d  %-15s%-15s%s%n" stage (distinct-at forgotten stage) (distinct-at kept stage)
          (= (pages forgotten stage) (pages kept stage))))

(doseq [[rule histories] [[:forget forgotten] [:keep kept]]]
  (let [rows (pages histories 25)]
    (prn 25 rule)
    (run! prn rows)
    (prn :bigrams (readings 2 rows))))

(comment
  (:pages-apart (latency (through-25 false)))
  (places "Il n’est pas hors de combat.")
  (places "re\u0302ver")
  (def phrase (-> (play start) (then split) (then gang)))
  (view phrase 0 0)
  (view (then (play start) (hold split [0 0 1] 1)) 0 0)
  (latency (variants (second (through-25 true)) 11
                     [{:phase :gang :forget true} {:phase :gang :forget false}]))
  (def counted (through-25 (at-noon {:twice :feedback}) false))
  (def due (then (first counted) gang))
  (view (then due (substitute split 0 1 "mentir")) 26 0)
  (mapv #(:offer (view % 24 0)) counted)
  (mapv #(get-in % [:log 24 :events 0 :proposal :forecast]) (through-25 false))
  (readings 1 stage-2)
  (readings 32 stage-6)
  (bits 2 ["at noon." "noon at." "at noon."])
  (readings 2 (apply mapv vector stage-6))
  (bits 2 (at-dates (histories 1) 0 [1 2 3]))
  (def here (at (histories 1) 2))
  (def so-far (through (games 1) 2))
  (onward so-far [split gang])
  (then (intervene here [[[:books 0 0] "at dusk."]]) split)
  (save! "local/return.edn" here)
  (reading! "output/noon.txt" here 0)
  (manuscripts (:end (play (open-game "local/return.edn") [split gang]))))
