(ns ring
  (:require [ludens.play :refer [latency onward play then variants view]]
            [ludens.position :refer [manuscripts position]]))

(def start
  (position "La vertu du catch, c'est d'être un spectacle excessif."
            ["The virtue of the catch gambles on spectacular excess."
             "The virtue of the cat is to be an excessive show."
             "The virtue of wrestling is to be an excessive spectacle."]))

(def split {:phase :split :echo true})
(def gang  {:phase :gang :order :walk})

(def opening (-> (play start) (then split) (then gang)))
(def game (onward opening (take 22 (cycle [split gang]))))

(doseq [record [opening game]]
  (println "Stage" (:number (:end record)))
  (run! println (manuscripts (:end record))))

(comment
  (view game 0 0)
  (latency (variants game 1 [{:phase :gang :forget true} {:phase :gang :forget false}])))
