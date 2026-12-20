(ns ludens.reader
  (:require [ludens.text :as text])
  (:import [java.nio.charset StandardCharsets]))

(defn sign [yes] (if yes 1 -1))

(def blank-fit
  {:adj (mapv #(assoc (vec (repeat 10 0)) % 1) (range 10))
   :det 1
   :rhs (vec (repeat 10 0))})

(defn reader
  ([] (reader 0 -1))
  ([fast slow] {:fast fast :slow slow :readout blank-fit}))

(defn- vote [fast i] (sign (bit-test fast i)))

(defn features [{:keys [fast slow]}]
  (conj (mapv #(vote fast %) (range 8)) slow 1))

(defn- dot [xs ys] (reduce +' (map *' xs ys)))

(defn- predict [{:keys [adj rhs]} x]
  (compare (dot x (map #(dot % rhs) adj)) 0))

;; The inverse is adj/det. Adding or removing one receipt is exact.
(defn- fit [{:keys [adj det rhs]} x y change]
  (let [u (mapv #(dot % x) adj)
        d (+' det (*' change (dot x u)))]
    (when-not (pos? d)
      (throw (ex-info "No such answer in the fit." {:features x :reply y})))
    {:adj (mapv (fn [row a]
                  (mapv (fn [p b] (/ (-' (*' d p) (*' change a b)) det)) row u))
                adj u)
     :det d
     :rhs (mapv #(+' %1 (* change y %2)) rhs x)}))

(defn add-receipt [readout x y] (fit readout x y 1))
(defn learn [player x y]  (update player :readout add-receipt x y))
(defn forget [player x y] (update player :readout fit x y -1))

(defn- tick [fast b]
  (let [b (bit-and 255 b)
        previous (bit-and 255 (bit-or (bit-shift-left fast 1) (bit-shift-right fast 7)))
        adjacent (bit-or (bit-shift-right b 1) (bit-shift-left (bit-and b 1) 7))]
    (bit-or (bit-and previous b) (bit-and previous adjacent) (bit-and b adjacent))))

(defn hear [player ^String letter]
  (update player :fast #(reduce tick % (.getBytes letter StandardCharsets/UTF_8))))

(defn observe [{:keys [slow fast] :as player} yes]
  (assoc player :slow (sign (pos? (+ slow (vote fast 4) (sign yes))))))

(defn listen [player window role]
  (when (empty? window)
    (throw (ex-info "Nothing to hear." {:role role})))
  (loop [p player, [letter & more] (text/characters window), n 1]
    (let [p (hear p letter)
          raised? (pos? (reduce + (map #(vote (:fast p) %) [0 2 6])))]
      (if (and more (not raised?))
        (recur p more (inc n))
        (let [x (features p)
              forecast (if (= role :offer) (predict (:readout p) x) 0)
              total (+ (x 1) (x 3) (x 5) (x 7) (:slow p) (* 2 forecast))]
          [p {:yes (pos? total) :heard n :forecast forecast}])))))

(defn arrivals [beat letters offer reply timing]
  (let [pair (vec (text/characters letters))
        missed (mapv (fn [i] {:beat beat :letter (pair i) :offset i})
                     (range (dec (:heard offer)) (dec (:heard reply))))
        answer {:beat beat :reply (:yes reply)}
        n (count missed)]
    (case timing
      :mute        [answer]
      :reply-first (into [answer] missed)
      :reply-last  (conj missed answer)
      :ordinary    (if (zero? n)
                     [answer]
                     (conj (pop missed) answer (peek missed))))))

(defn receive [player events]
  (reduce (fn [p {:keys [letter reply]}]
            (if letter (hear p letter) (observe p reply)))
          player events))
