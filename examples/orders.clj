(ns orders
  (:require [ludens.play :refer [latency variants view]]))

(binding [*out* (java.io.StringWriter.)] (load-file "noon.clj"))

(def moves (take 96 (cycle [noon/split noon/gang])))

;; Only the first return varies. Within each pair, one keeps and one forgets.
(defn pair [move]
  (variants noon/start moves 1 [(assoc move :forget false) (assoc move :forget true)]))

(def ordinary (pair noon/gang))
(def both     (pair (assoc noon/gang :order-on :return)))
(def neither  (pair {:phase :gang}))

(doseq [[label games] [[:ordinary ordinary] [:both both] [:neither neither]]]
  (prn label (mapv #(select-keys (view % 1 0) [:forgotten :appointment]) games)
       (select-keys (latency games) [:forecasts-differ :offers-differ :pages-apart])))

(comment
  (view (first both) 1 0)
  (latency neither))
