(ns ludens.reader
  (:require [ludens.fit :as fit]
            [ludens.neurons :as neurons]
            [ludens.text :as text])
  (:import [java.nio.charset StandardCharsets]))

(def sign neurons/sign)

(defn features
  "A duplicate goes only to the fit. Keep the constant in the last place."
  [{:keys [fast slow twice]}]
  (let [x (neurons/features fast slow)]
    (case twice
      nil x
      :bias (conj x 1)
      :feedback (conj (pop x) (neurons/feedback fast) 1))))

(defn empty-fit [player] (fit/blank (count (features player))))
(defn without-fit [player] (assoc player :readout (empty-fit player)))

(defn reader
  ([] (reader 0 -1))
  ([fast slow] (reader fast slow {}))
  ([fast slow {:keys [twice] :as options}]
   (when-not (and (map? options) (every? #{:twice} (keys options))
                  (contains? #{nil :bias :feedback} twice))
     (throw (ex-info "Choose :bias or :feedback to count twice." options)))
   (without-fit (cond-> {:fast fast :slow slow} twice (assoc :twice twice)))))

(def blank-fit "The original reader's empty fit." (:readout (reader)))

(defn features? [xs]
  (and (vector? xs) (every? #{-1 1} xs) (= 1 (peek xs))))

(defn reader? [{:keys [fast slow readout twice] :as player}]
  (and (neurons/fast? fast) (#{-1 1} slow) (contains? #{nil :bias :feedback} twice)
       (fit/valid? readout) (= (count (:rhs readout)) (count (features player)))))

(defn add-receipt [readout x y]
  (fit/learn (or readout (fit/blank (count x))) x y))

(defn learn [player x y]  (update player :readout fit/learn x y))
(defn forget [player x y] (update player :readout fit/forget x y))

(defn hear [player ^String letter]
  (update player :fast #(reduce neurons/tick % (.getBytes letter StandardCharsets/UTF_8))))

(defn observe [{:keys [slow fast] :as player} yes]
  (assoc player :slow (neurons/observe fast slow yes)))

(defn listen [player window role]
  (when (empty? window)
    (throw (ex-info "Nothing to hear." {:role role})))
  (loop [p player, [letter & more] (text/characters window), n 1]
    (let [p (hear p letter)]
      (if (and more (not (neurons/raised? (:fast p))))
        (recur p more (inc n))
        (let [forecast (if (= role :offer) (fit/predict (:readout p) (features p)) 0)]
          [p {:yes (neurons/answer? (:fast p) (:slow p) forecast) :heard n :forecast forecast}])))))

(defn arrivals [beat letters offer reply timing]
  (let [pair (vec (text/characters letters))
        missed (mapv (fn [i] {:beat beat :letter (pair i) :offset i})
                     (range (dec (:heard offer)) (dec (:heard reply))))
        answer (assoc (select-keys reply [:token]) :beat beat :reply (:yes reply))
        n (count missed)]
    (case timing
      :mute        [answer]
      :reply-first (into [answer] missed)
      :reply-last  (conj missed answer)
      :ordinary    (if (zero? n)
                     [answer]
                     (conj (pop missed) answer (peek missed))))))

(defn- arrive [player {:keys [letter reply]}]
  (if letter (hear player letter) (observe player reply)))

(defn receive [player events] (reduce arrive player events))

(defn votes [{:keys [fast slow]}]
  {:fast fast :slow slow :feedback (neurons/feedback fast)})

(defn view
  "Watch an offer and the arrivals that follow it, without changing the reader."
  [player window arrivals]
  (let [[giver offer] (listen player window :offer)
        plain (neurons/answer? (:fast giver) (:slow giver) 0)]
    {:offer (merge (votes giver) offer {:without-forecast plain :changed (not= plain (:yes offer))})
     :arrivals (mapv #(merge %1 (votes %2)) arrivals (rest (reductions arrive giver arrivals)))}))
