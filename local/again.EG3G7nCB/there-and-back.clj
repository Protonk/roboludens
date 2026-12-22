(ns there-and-back
  "A reply to Will you hold YOUR place? at Protonk/roboludens 4c60c06.
   Run ./play /path/to/there-and-back.clj from the checkout.
   One use means one setting of the switch, squeeze or release."
  (:require [ludens.play :as p]
            [ludens.save :as save]
            [ludens.trace :as t]))

(def room "local/home.WFagsYUX/")
(load-file (str room "take.clj"))
(defn record-path [id] (str room "run/" id ".edn"))

;; Fix the plan before touching the instrument. Both players do exactly
;; the same thing at beat 10. Point at book zero and act on your own vote.
;; At beat 20 hold the book numbered after your seat.
(defn orders [reader seat]
  [[0 (get-in (take-my-hand/my reader) [:vote :yes])]
   [seat true]])

;; The referee connects the wires. No pages, movement receipts, or copy
;; labels get back to the controller between the first and second orders.
(defn execute [desk [[b x] [c y]] first-wire last-wire]
  (let [first-move (first-wire desk b x)
        search take-my-hand/search-books
        g (p/play desk [first-move search search])]
    (p/then g (last-wire (:end g) c y))))

(def origin [0 0 1])
(defn trial [opening seat ride repair]
  (let [stem (str "ride-" ride "-" opening)
        {:keys [readers desk]} (take-my-hand/open-desk (record-path (str stem "-handoff")))
        plan (orders (readers seat) seat)
        flipped (= ride 7)
        wire #(take-my-hand/apparatus (and flipped %))
        suffix (execute desk plan (wire (not= repair :early)) (wire (= repair :never)))
        ;; Both commitments have been executed. Only now bring the visitor in.
        prefix (save/open-game (record-path stem))
        frames (t/trace prefix suffix)
        route (mapv second (t/follow frames origin))
        grip (get-in suffix [:log 3 :supplies :hold :at])
        pinned (get-in suffix [:log 3 :events 0 :move :fixed])
        desks (p/replay suffix)]
    (assert (= [10 12 16 20 22] (mapv #(get-in % [:clock :beat]) desks)))
    {:plan plan :opening opening :seat seat :ride ride :repair repair
     :route (mapv #(first (route %)) [3 4 6 7])
     :desks desks :origins (mapv :origins (subvec frames 4))
     :success (and (= grip (route 6) (route 7) [seat 0 1])
                   (boolean (some #{[seat 1]} pinned)))}))

(defn examine [repair seat]
  (let [games (vec (for [i [0 1] k [6 7]] (trial i seat k repair)))
        won (count (filter :success games))]
    (assert (= (if (= repair :between) 4 2) won))
    (when (= repair :between)
      (doseq [[a b] (partition 2 games)] (assert (= (:plan a) (:plan b))))
      (assert (apply = (map :desks games)))
      (assert (apply = (map :origins games)))
      (doseq [g games]
        (prn (select-keys g [:seat :opening :ride :plan :route])))
      (println "At beat 12")
      (run! println (take-my-hand/lines (get-in games [0 :desks 1])))
      (let [origins (first (:origins (first games)))]
        (prn :middle-words-came-from (mapv #(first (get-in origins [% 0 1])) [0 1 2]))
        (assert (= (if (zero? seat) [0 1 2] [1 0 2])
                   (mapv #(first (get-in origins [% 0 1])) [0 1 2])))))
    (prn :repair repair :seat seat :wins won :trials (count games))
    games))

;; At the supplied desk the operator releases and the passenger squeezes.
;; The two seats below are alternative performances on fresh copies.
(def hand (take-my-hand/open-desk (record-path "hand")))
(doseq [k [6 7]]
  (assert (= hand (take-my-hand/open-desk (record-path (str "ride-" k "-0-handoff"))))))
(def operator (examine :between 0))
(def passenger (examine :between 1))

;; Even the two different plans produce identical desks up to beat 20.
;; Only the visitor compares origins. The first plan brings every word
;; home. The other transposes exactly the two copies of my.
(defn original-row [book] (mapv #(vector book 0 %) (range 3)))
(def original (mapv #(vector (original-row %)) (range 3)))
(def exchanged (assoc-in (assoc-in original [0 0 1] [1 0 1]) [1 0 1] [0 0 1]))
(assert (apply = (map #(subvec (:desks %) 0 4) (concat operator passenger))))
(doseq [[games expected] [[operator original] [passenger exchanged]]
        trial games]
  (assert (= [expected expected expected] (subvec (:origins trial) 0 3))))

;; What if the mechanic comes early, or never shows up?
(doseq [when-repaired [:early :never] seat [0 1]]
  (examine when-repaired seat))
