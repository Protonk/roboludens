(ns ludens.letters
  (:require [clojure.string :as str]
            [ludens.text :as text]))

(defn sites [words minimum]
  (vec (keep-indexed (fn [i word] (when (>= (text/length word) minimum) i)) words)))

(defn partner [words i seat]
  (let [step (if (zero? seat) 1 -1)
        next-place #(mod (+ % step) (count words))
        others (->> (iterate next-place i)
                    (drop 1)
                    (take (dec (count words)))
                    (filter #(>= (text/length (words %)) 3)))
        end (text/tail (words i) 2)]
    (or (first (filter #(= end (text/tail (words %) 2)) others))
        (first others))))

(defn pair [number word seat i]
  (let [letters (text/tail word 2)]
    (when-not (re-matches #"\p{L}{2}" letters)
      (throw (ex-info "Give a pair of letters." {:word word})))
    {:number number :letters letters :giver seat :place i :deliveries 0}))

(defn give [words {:keys [place letters] :as pair}]
  (let [word (get words place)]
    (when-not (and word (>= (text/length word) 3) (str/ends-with? word letters))
      (throw (ex-info "The pair has left this word." pair)))
    [(assoc words place (first (text/split-end word 2))) (assoc pair :place -1)]))

(defn take-at [words pair i]
  (when-not (and (= -1 (:place pair)) (get words i))
    (throw (ex-info "This pair needs an open hand and a destination." pair)))
  [(update words i str (:letters pair))
   (-> pair (assoc :place i) (update :giver #(- 1 %)) (update :deliveries inc))])

(defn restore [page {:keys [pair origin]}]
  (let [[words loose] (give (text/cut text/letters page) pair)
        [words home] (take-at words loose origin)]
    [(text/render text/letters page words) home (words (:place pair))]))
