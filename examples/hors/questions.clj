(ns questions
  (:require [ludens.concordance :as c]))

(def french
  ["Il est hors de combat pour la journée."
   "Il est hors de prix pour nous."
   "Il est hors de question de revenir."])

(defn ask-again [line]
  (let [gap (c/cover line 4)]
    (mapv #(apply c/reveal gap %) [[2 0] [3 0] [3 1] [4 1] [4 2]])))

(defn across [line]
  (mapv (fn [[place left right]] (c/reveal (c/cover line place) left right))
        [[1 0 3] [2 0 2] [3 1 1] [4 2 0] [5 3 0]]))

(def cues (distinct (mapcat #(concat (ask-again %) (across %)) french)))
