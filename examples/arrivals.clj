(ns arrivals
  (:require [ludens.detector :refer [readings]]
            [ludens.journey :refer [identity-translation journey routes seatings]]
            [ludens.play :refer [latency play view]]
            [ludens.position :refer [manuscripts]]
            [ludens.save :refer [open-game]]))

(def journeys
  (if (seq *command-line-args*)
    (mapv open-game *command-line-args*)
    (load-file "examples/watch.clj")))

(def moves
  (take 96 (cycle [{:phase :split :echo true} {:phase :gang :order :walk}])))

(defn run [records]
  (update-vals (seatings records) (fn [row] (mapv #(play % moves) row))))

(def games (run journeys))
(def width (if (seq *command-line-args*) 32 2))

(doseq [condition [:whole :without-fit :fresh]]
  (let [row (games condition)]
    (prn condition (latency row))
    (prn :across width (:across (readings width (mapv #(manuscripts (:end %)) row))))))

(comment
  (def first-offer (:offers-differ (latency (:whole games))))
  (when first-offer (mapv #(apply view % first-offer) (:whole games)))
  (def echoes (run (mapv #(journey "La montre avance." % identity-translation) routes)))
  (latency (:whole echoes))
  (latency (mapv #((games %) 0) [:whole :without-fit :fresh]))
  (latency (mapv (games :whole) [0 2])))
