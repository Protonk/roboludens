(ns return
  "Run ./play return. Try (help) or read epistolary/FABLE.md."
  (:require [clojure.repl :refer [doc source]]
            [ludens.order :as order]
            [ludens.return :as stroke :refer [possible-sevenths return-stroke?]]
            [ludens.table :refer :all]))

(def ends  (then (take-over :ends)  :pin-one :brief))
(def round (then (take-over :round) :pin-one :brief))

(def kits
  {:original nil
   :pencil {:pencil true}
   :carbon {:carbon true}
   :string {:string :working}
   :both   {:carbon true :string :working}
   :loose  {:carbon true :string :loose}
   :short  {:carbon true :string :short}
   :short-pencil {:carbon true :pencil true :string :short}
   ;; Opus, 22 December 2026. The short string passes through Three's hand.
   :held   {:carbon true :string :short :hand 3}
   :shears {:carbon true :string :short :hand 3 :shears true}
   :pair   {:carbon true :string :short :scissors #{3 5}}})

(defn deal
  "Fit a named kit or your own map at six. Try at most three hearings."
  [six kit]
  (let [parts (if (keyword? kit) (kits kit ::missing) kit)]
    (resume (if parts (fit six parts) six) 3)))

;; A name for every hand, even the ones that print alike.
(def hands (into {} (for [kit (keys kits)] [kit (mapv #(deal % kit) [ends round])])))
(def a (first (:string hands)))
(def b (second (:string hands)))
(def here (take-over))

(defn help []
  (println "Four has answered. Something holds the plug.")
  (println "  (show here)       (last-move here)        (mail here 3)")
  (println "  (def freed (then here (cut :string) :close))")
  (println "  (possible-sevenths (mail freed 3))")
  (println "  (mapv page [a b]) (mapv show (:pencil hands))")
  (println "  (source stroke/close)                     epistolary/FABLE.md"))

(comment
  (def earlier (before here [:hearing 8]))
  (def poised (then earlier :call))
  (mapv show (take-last 3 (unfold here)))
  (= (:pending poised) (:pending here))
  (show (then here :lift :close))
  (def mislay (move [x] (assoc x :pin nil)))
  (last-move (then here mislay))
  (def another (deal round {:pencil true :string :working}))
  (def ready (first (:pair hands)))
  (:strokes ready)
  (show (then ready (contact 3) (contact 5) :close))
  (save! "local/another.edn" another)
  (open-game "local/another.edn"))
