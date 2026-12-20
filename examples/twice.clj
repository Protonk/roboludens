(ns twice
  (:require [ludens.play :refer [replay then]]))

(binding [*out* (java.io.StringWriter.)] (load-file "noon.clj"))

(def through 96)

(defn play-on [game]
  (reduce then game (take (- through 25) (cycle [noon/gang noon/split]))))

(println "At 25, followed through" through)

(doseq [forget? [false true]
        options [{} {:twice :bias} {:twice :feedback}]]
  (let [games (noon/through-25 (noon/at-noon options) forget?)
        histories (mapv (comp replay play-on) games)
        at-25 #(get-in % [:log 24 :events 0 :proposal])
        [pages _ fits] (noon/distinct-at histories 25)]
    (prn (if forget? :forget :keep) (:twice options :once)
         :forecasts (mapv (comp :forecast at-25) games)
         :offers (mapv (comp :yes at-25) games)
         :fits fits :arrangements pages
         :first-different-pages-after-six
         (first (for [stage (range 7 (inc through))
                      :when (< 1 (first (noon/distinct-at histories stage)))]
                  stage)))))
