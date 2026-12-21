(ns hors
  (:require [clojure.edn :as edn]
            [clojure.java.io :as io]
            [ludens.concordance :as c]
            [ludens.detector :refer [bits readings]]
            [ludens.journey :as trip]
            [ludens.play :refer [from-journeys latency pages replay]]
            [ludens.position :refer [manuscripts]]
            [ludens.trace :as trace]))

(load-file "examples/hors/questions.clj")

(defn read-shelves [directory]
  (into {} (for [s [:fr :en :nature]]
             [s (edn/read-string (slurp (io/file directory (str (name s) ".edn"))
                                        :encoding "UTF-8"))])))

(def shelves (read-shelves (or (first *command-line-args*) "examples/hors")))

(defn hear [shelf cues]
  (mapv #(c/ask (shelves shelf) %) cues))

(defn listen [line]
  (let [within (questions/ask-again line)
        across (questions/across line)]
    (into {} (for [s (keys shelves)]
               [s {:more (hear s within) :across (hear s across)}]))))

(def hearings (mapv listen questions/french))

(defn answer [{:keys [status answers] :as hearing}]
  (or (c/choose hearing :unique) (when (seq answers) (count answers)) status))

(println "Each row gives the sole completion, the count of alternatives, or :silent.")
(doseq [[line record] (map vector questions/french hearings)]
  (println line)
  (doseq [[s {:keys [more across]}] record]
    (prn s :more (mapv answer more) :across (mapv answer across))))

(def route {:route [:fr :en] :early false})
(def plain "He is out of action for the day.")

(def frame {:question {:place 4 :gap :word :left 2 :right 0}
            :rule :unique :span [2 0] :before "He is " :after " for the day." :fallback plain})

(defn consult [table options]
  (fn [departure _ _]
    (c/delivery (c/ask table (c/cue departure (:question options))) options)))

(def witness (consult (:en shelves) frame))

(defn cross [translate] (trip/journey (first questions/french) route translate))

(def blind (trip/journey "Il est hors de ___ pour la journée." route
                         (consult (:en shelves) (assoc-in frame [:question :gap] :between))))
(def action (cross (constantly plain)))
(def combat (cross (constantly "He is out of combat for the day.")))
(def supplied (cross witness))
(def books [action combat supplied])
(def moves (take 96 (cycle [{:phase :split :echo true} {:phase :gang :order :walk}])))

(defn run [records] (from-journeys records moves))
(def game (run books))
(def history (replay game shelves))
(def controls (mapv #(run [% action action]) books))
(def histories (mapv replay controls))

(def receipt (get-in supplied [:log 0 :steps 0 :consultation]))
(def trail (trace/trace game))
(def appearances (when-let [phrase (:phrase receipt)] (trace/appearances trail phrase)))

(prn :blind (trip/replay blind shelves))
(prn :witness (c/summary (:hearing receipt)))
(doseq [run (partition-by :origins appearances)]
  (prn :stages (mapv :stage run) :origins (:origins (first run))))
(run! println (manuscripts (:start game)))
(run! println (manuscripts (:end game)))
(prn :bigrams (bits 2 (manuscripts (:end game))))
(doseq [[a b] [[0 1] [1 2] [0 2]]]
  (prn :controls a b (select-keys (latency [(controls a) (controls b)])
                                  [:events-differ :exchanges-differ])))
(prn :across (:across (readings 2 (pages histories 96))))

(comment
  (trace/follow trail [2 0 4])
  (mapv #(cross (consult (shelves %) frame)) [:nature :fr :en])
  (cross (consult (:fr shelves) (assoc frame :rule [:supply "combat"])))
  (c/summary (get-in hearings [0 :fr :more 0]))
  (c/summary (get-in hearings [0 :en :more 0]))
  (get-in supplied [:log 0 :steps 0 :consultation])
  (manuscripts (history 11))
  (latency (subvec controls 1))
  (pages histories 12))
