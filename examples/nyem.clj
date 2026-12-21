(ns nyem
  (:require [clojure.string :as str]
            [ludens.detector :refer [readings]]
            [ludens.play :refer [hearing latency onward play sit-in substitute view]]
            [ludens.position :refer [manuscripts position]]
            [ludens.reader :refer [reader]]))

(def lines
  [["Tu gardes ma place ?" "Will you save my seat?" "Will you hold my place?" "Keep my place for me?"]
   ["Tu rentres déjà ?" "Are you leaving already?" "Going so soon?" "You're off already?"]
   ["Je reviens tout de suite." "I'll be right back." "I'll come straight back." "I'll be back in a moment."]])

(def clear {:phase :split :echo true})
(def brief (assoc clear :nyem :all))
(def gang  {:phase :gang :order :walk})

;; Keep the answers for eight rounds. Two searches settle every loan.
(defn meet [rows]
  (let [[source & books] (map #(str/join "\n\n" %) (apply map vector rows))
        keep-answer (assoc gang :forget false :order-on :return)]
    (play (position source books)
          (apply concat (repeat 8 [clear keep-answer keep-answer])))))

(def home (meet lines))
(def away (meet (reverse lines)))
(def here (:end home))
(def seat (- 1 (get-in here [:next 0 1] 0)))
(def visitor (get-in away [:end :clock :players seat]))

(def tables
  [(play here)
   (sit-in here seat visitor)
   (sit-in here seat (reader))])

(defn deal
  "Play twelve stages at each table, beginning with the split you supply."
  ([opening] (deal opening brief))
  ([opening later]
   (let [moves (cons opening (take 11 (cycle [gang later])))]
     (mapv #(onward % moves) tables))))

(defn show
  ([games] (show games 0))
  ([games book]
   (let [pages (mapv #(manuscripts (:end %)) games)]
     (doseq [row pages] (println (row book)) (println))
     (prn :across (:across (readings 2 pages))))))

(def games (deal brief))
(show games)

(comment
  (show games 1)
  (hearing (games 0) 24 0)
  (view (games 0) 24 0)
  (show (deal clear clear))
  (show (deal (assoc clear :nyem [1])))
  (show (deal (substitute brief 2 1 "reste")))
  (latency [(games 0) (games 1)]))
