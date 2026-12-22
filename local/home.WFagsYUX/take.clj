(ns take-my-hand
  "Play from a bare desk. No visitor, historical log or starting seat is loaded."
  (:require [clojure.edn :as edn]
            [ludens.game :as game]
            [ludens.play :as p]
            [ludens.reader :as r]
            [clojure.string :as str]))

(defn open-desk [file] (edn/read-string (slurp file)))
(defn lines [here] (mapv first (:books here)))
(def split {:phase :split})
(def search-books {:phase :gang})
(defn switch [socket squeeze?]
  (if squeeze? (p/hold split [socket 0 1] 1) split))
(defn my [reader]
  (let [[person vote] (r/listen reader "my" :offer)]
    {:reader person :vote vote :address [(if (:yes vote) 0 2) 0 1]}))

(defn ordinary [here reader]
  (let [claim (my reader)]
    (assoc claim :arrival (get-in here [:clock :beat]) :cue "my"
           :game (p/then (p/play here) (p/hold split (:address claim) 1)))))

;; A fixed grip on YOUR. The pilot can read only the resulting page.
;; If the slip persists, the three copies cycle in the positive direction.
;; Otherwise YOUR remains pinned and the other two exchange.
(defn decide [chair belief pages]
  (let [reversed? (= "Take my hand." (pages 1))
        wrong? (if (zero? chair) reversed? (not reversed?))
        held? (not= belief wrong?)
        old (if held? 0 2)]
    {:reversed? reversed?
     :socket (if reversed? (mod (inc old) 3) (- 2 old))
     :squeeze? (not reversed?)}))

(defn apparatus
  "The two wires are socket selection and squeeze. Only the latter can be
   reversed."
  [reversed?]
  (fn [here socket squeeze?] (switch socket (not= squeeze? reversed?))))

(defn test-and-hold
  "Both readers continue to see all pages. Only one operates the apparatus.
   There is no access to a prior position. Decide once, before the searches."
  [{:keys [desk readers]} chair press]
  (let [{:keys [vote reader]} (my (readers chair))
        first-stroke (press desk 1 true)
        [there _] (game/step desk first-stroke)
        plan (decide chair (:yes vote) (lines there))
        record [{:arrival (get-in desk [:clock :beat]) :to chair :word "my" :vote vote
                 :command [1 true]}]]
    (loop [here there rs (assoc readers chair reader) moves [first-stroke] events record]
      (let [pages (lines here)
            rs (mapv #(r/hear % (str/join "\n" pages)) rs)
            events (conj events {:to :both :arrival (get-in here [:clock :beat]) :lines pages})]
        (case (count moves)
          4 {:plan plan :readers rs :moves moves :desk here :events events}
          3 (let [m (press here (:socket plan) (:squeeze? plan))]
              (recur (first (game/step here m)) rs (conj moves m)
                     (conj events {:at (get-in here [:clock :beat]) :command plan})))
          (recur (first (game/step here search-books)) rs (conj moves search-books) events))))))

(comment
  (def here (open-desk "local/home.WFagsYUX/run/hand.edn"))
  (mapv #(select-keys (my %) [:vote :address]) (:readers here))
  (lines (:desk (test-and-hold here 1 (apparatus false))))
  (lines (:desk (test-and-hold here 1 (apparatus true)))))
