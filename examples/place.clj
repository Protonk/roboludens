(ns place
  (:require [ludens.detector :refer [readings]]
            [ludens.play :refer [at hold latency onward pages replay sit-in substitute variants view]]
            [ludens.trace :refer [appearances follow trace]]))

(binding [*out* (java.io.StringWriter.)] (load-file "examples/nyem.clj"))

(def tables (nyem/deal (substitute nyem/brief 0 3 "glace")))
(def opening (onward nyem/home (map :supplies (:log (tables 0)))))
(def chair (get-in opening [:end :next 0 1]))
(defn occupant [game] (get-in game [:end :clock :players chair]))

;; One round at I. Restore the reader who got up, leave the books alone.
(defn visit [guest]
  (onward (sit-in (:end opening) chair (occupant guest))
          [nyem/brief nyem/gang nyem/gang]))

(def visits (mapv visit tables))
(def back (sit-in (:end (visits 2)) chair (occupant opening)))
(def other (sit-in (:end back) (- 1 chair) (occupant (visits 1))))
(def game (onward other (take 96 (cycle [nyem/brief nyem/gang]))))

;; We saw the question at 56 before choosing the move.
(def games
  (variants game 56 [nyem/gang
                     (hold nyem/gang [0 0 0] 5)
                     (hold nyem/gang [0 0 4] 1)]))

(def histories (mapv replay games))
(def trails (mapv #(trace opening (visits 2) back %) games))

(defn line [stage book paragraph]
  (mapv #(get-in (at % stage) [:books book paragraph]) histories))

(defn occasions [phrase]
  (mapv #(filterv (fn [hit] (<= 56 (:stage hit))) (appearances % phrase)) trails))

(defn show [where row]
  (apply printf "%-10s  %-24s %-24s %s%n" where row))

;; [stage book paragraph]
(show "" ["Ordinary" "Hold the question" "Hold ‘place’"])
(doseq [where [[56 0 0] [57 0 0] [58 0 0] [58 2 0] [63 1 1] [80 1 2]]]
  (show where (apply line where)))
(show "Stage 81" (mapv #(str "Beat " (get-in (at % 81) [:clock :beat])) histories))

(comment
  (view (games 1) 56 0)
  (mapv #(get-in (view % 62 1) [:order :words]) games)
  (occasions "Will you hold my place?")
  (occasions "I'll be right back.")
  (mapv #(at % 80) trails)
  (follow (trails 1) [2 0 2])
  (readings 2 (pages histories 80))
  (latency games)
  (variants game 56 (mapv #(hold nyem/gang [0 0 %] 1) (range 5))))
