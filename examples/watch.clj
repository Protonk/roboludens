(ns watch
  (:require [ludens.journey :as trip]
            [ludens.position :refer [manuscripts]]
            [ludens.detector :refer [bits]]))

(def french  "La montre avance.")
(def german  "Die Uhr geht vor.")
(def english "The clock runs fast.")

;; These are the replies I supplied to the actual departures.
(def replies
  {[:fr :de "La montrece avan."] german
   [:de :en "Die Uhr geht vor."] english
   [:en :fr "The clo runs fast."] french
   [:fr :en "La montre avance."] english

   [:fr :en "La montrece avan."] english
   [:en :de "The clo runs fast."] german
   [:de :fr "Die Uhr gehtck vor."] french
   [:fr :en "La mont avance."] english})

(defn translate [text from to]
  (or (replies [from to text])
      (throw (ex-info "A new departure needs an answer." {:leg [from to text]}))))

(def journeys (mapv #(trip/journey french % translate) trip/routes))
(def start (trip/entrance journeys))

(doseq [[journey page] (map vector journeys (manuscripts start))]
  (prn (:route journey) (if (:early journey) :early :ordinary) page))

(comment
  (map :departure (get-in (journeys 0) [:log 0 :steps]))
  (bits 2 (manuscripts start)))

journeys
