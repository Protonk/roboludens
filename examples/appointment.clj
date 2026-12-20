(ns appointment
  (:require [ludens.detector :refer [readings]]
            [ludens.play :refer [latency pages replay substitute then variants view]]))

(binding [*out* (java.io.StringWriter.)] (load-file "noon.clj"))

(def choices
  [noon/split
   (substitute noon/split 0 1 "mentir")
   (substitute noon/split 0 1 "sentir")])

(def through 96)
(def dates (range 26 (inc through)))
(def moves (take (- through 26) (cycle [noon/split noon/gang])))

(defn continuations [game]
  (variants (:end (then game noon/gang)) moves 26 choices))

(def games
  (let [[a b] (noon/through-25 (noon/at-noon {:twice :feedback}) false)]
    {:A (continuations a) :B (continuations b)}))

(def words (mapv #(get-in % [:log 0 :events 0 :word]) (:A games)))
(def histories (update-vals games #(mapv replay %)))

(defn across [side stage]
  (:across (readings 2 (pages (histories side) stage))))

(doseq [[word a b] (map vector words (:A games) (:B games))]
  (prn word (mapv #(select-keys (:offer (view % 26 0)) [:forecast :yes]) [a b])
       (select-keys (latency [a b]) [:forecasts-differ :offers-differ :replies-differ
                                    :exchanges-differ :pages-differ :pages-reunite])))

(doseq [side [:A :B]]
  (let [apart (filter #(some pos? (across side %)) dates)]
    (prn side :first (first apart) :stages-apart (count apart) :at through (across side through))))

(when-let [stage (first (filter #(not= (across :A %) (across :B %)) dates))]
  (prn :first-different-readings stage :A (across :A stage) :B (across :B stage)))

(comment
  (view (second (:A games)) 26 0)
  (latency (:B games))
  (pages (:A histories) 96)
  (across :B 96))
