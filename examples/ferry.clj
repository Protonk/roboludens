(ns ferry
  "Run ./play ferry. All the archived hearings can be played offline."
  (:require [clojure.edn :as edn]
            [clojure.repl :refer [doc source]]
            [ludens.clock :as clock]
            [ludens.ferry :as f]
            [ludens.lesson :as lesson]
            [ludens.envelope :as save]))

(def deck (edn/read-string (slurp "examples/lesson/deck.edn")))
(def extra (assoc deck :last ["You may ask once."]))

(defn worlds [dir instructions]
  (let [hear (fn [model]
               (let [book (lesson/open-book (str "examples/" dir "/" model ".edn"))]
                 (lesson/library instructions book)
                 book))]
    (f/cards (hear "q4") (hear "q8"))))

(def original (worlds "lesson" deck))
(def amended (worlds "ferry" extra))
(def offers (f/agenda))
(def schools [:private :lend :private-cut :lend-cut])
(defn school [s] (case s (:private :private-cut) :private (:lend :lend-cut) :lend))
(defn calendar [s clock]
  (if (#{:private-cut :lend-cut} s) (mapv #(assoc % :price nil) clock) clock))

(defn raise
  "Rebuild a single education. Try (raise :lend 0)."
  ([s seat] (raise s seat offers))
  ([s seat clock]
   (f/educate (original seat) seat (school s) (calendar s clock) [])))

(defn replay
  "Both contestants at a particular fitting, before another edit is offered."
  [s seat step i]
  (let [{:keys [pilot candidate offer]} (nth (:log (raise s seat)) step)
        fly #(f/flight (original seat) (:fit (f/split seat)) (school s) offer % i)]
    [(fly pilot) (fly candidate)]))

(defn- ledger [entries]
  (reduce (fn [totals {:keys [incumbent challenger accepted fee]}]
            (-> (merge-with + totals incumbent challenger)
                (update :accepted + (if accepted 1 0))
                (update :fabrication + fee)
                (update :bill + fee)
                (update :net - fee)))
          {:accepted 0 :fabrication 0} entries))

(defn train
  "Keep each rack at every change of tariff. Count both trials, including
   failed challenges. The clock, seat and school regenerate every flight."
  [s clock]
  (let [runs (mapv #(raise s % clock) (range (count original)))
        stops (range 0 (inc (count clock)) 48)]
    {:programs (into (sorted-map) (for [n stops] [n (mapv #(f/position % n) runs)]))
     :ledger (mapv (fn [[a b]] (ledger (mapcat #(subvec (:log %) a b) runs)))
                   (partition 2 1 stops))}))

(defn fork
  "Same pilot and pair. Physically remove the line, then put it back."
  [world pilot route relief]
  (let [terms {:relief relief :price 2}]
    {:cut (f/sail (dissoc world :line) pilot route (assoc terms :price nil))
     :joined (f/sail world pilot route terms)}))

(defn- count-trip [acc {:keys [cut joined]}]
  (let [near (:call (:near joined)) far (:call (:far joined))
        repaired (and (:home joined) (not (:home cut)))
        spoiled (and (:home cut) (not (:home joined)))]
    (cond-> (-> acc (update :trips inc)
                (update :tokens + (:tokens joined))
                (update :cut-net + (:net cut))
                (update :net + (:net joined)))
      (:home cut) (update :cut inc)
      (:home joined) (update :joined inc)
      near (update :near inc)
      far (update :far inc)
      repaired (update (if near :near-repairs :far-repairs) inc)
      spoiled (update (if near :near-spoils :far-spoils) inc))))

(defn exam
  "All ordered pairs of unseen cues on each card. For the amendment use
   only the first sixteen residents. No further selections or rewards."
  [worlds programs relief]
  (reduce count-trip
          (zipmap [:trips :cut :joined :near :far :near-repairs :near-spoils
                   :far-repairs :far-spoils :cut-net :net :tokens] (repeat 0))
          (for [seat (range (count worlds))
                route (f/pairs (:exam (f/split seat)))]
            (fork (worlds seat) (programs seat) route relief))))

(defn- score [worlds pilots]
  (into {} (for [r [:stay :lend :blank]] [r (exam worlds pilots r)])))

(defn results
  "The full experiment, with the part order as the only clock input."
  ([] (results offers))
  ([clock]
   {:clock clock
    :runs (into {}
                (for [s schools
                      :let [run (train s clock)
                            racks (:programs run)]]
                  [s (assoc run
                            :original (into (sorted-map)
                                            (for [[n pilots] racks] [n (score original pilots)]))
                            :amended (score amended (racks (count clock))))]))}))

(def file "examples/ferry/first.edn")
(defn record! [path] (save/write-record! path :ferry (results)))
(defn read-run [path]
  (let [[kind run] (save/read-record path)]
    (when-not (= kind :ferry) (throw (ex-info "Expected a ferry run." {:kind kind})))
    run))
(def first-run (delay (read-run file)))

(defn pilot
  ([s seat] (pilot s seat 192))
  ([s seat n] (get-in @first-run [:runs s :programs n seat])))

(defn scores
  ([] (scores 192 :lend))
  ([n relief]
   (into {} (for [s schools]
              [s (get-in @first-run [:runs s :original n relief])]))))

(defn routes
  "Two extra interventions on exactly the same hand. No refitting."
  [world rack route]
  (let [run #(f/sail world rack route {:relief :lend :price 2 :first-call %})]
    (assoc (fork world rack route :lend)
           :forced (run :force) :reserved (run :reserve)
           :blank (f/sail world rack route {:relief :blank :price 2}))))

(defn contrast [{:keys [cut joined forced reserved blank]}]
  (cond-> #{}
    (:home forced) (conj :forced)
    (:home reserved) (conj :reserved)
    (:home joined) (conj :joined)
    (and (:home joined) (not (:home blank))) (conj :letter-helped)
    (and (:home blank) (not (:home joined))) (conj :letter-hurt)
    (and (get-in joined [:far :call]) (:home joined) (not (:home cut)))
    (conj :far-repaired)
    (and (get-in joined [:far :call]) (:home joined) (not (:home cut))
         (not (:home forced)) (not= (get-in joined [:near :act]) (get-in forced [:near :act])))
    (conj :contradiction)))

(defn hands [worlds racks]
  (for [seat (range (count worlds)) route (f/pairs (:exam (f/split seat)))]
    (let [r (routes (worlds seat) (racks seat) route)]
      {:seat seat :route route :trips r :events (contrast r)})))

(defn audit [run]
  (into {}
        (for [s schools
              :let [racks (get-in run [:runs s :programs 192])]]
          [s (frequencies (mapcat :events (hands original racks)))])))

(defn sensitivity
  "Keep the cost, pairings and roles fixed. Change only which part is offered."
  [offset]
  (let [clock (f/agenda (subs @clock/strip offset))]
    (into {}
          (for [s schools
                :let [racks (get-in (train s clock) [:programs 192])
                      pair #(let [r (exam % racks :lend)] [(:cut r) (:joined r)])]]
            [s {:gates (reduce + (map count racks))
                :stay (:cut (exam original racks :stay))
                :all (pair original)
                :bare (pair (subvec original 0 16)) :new (pair amended)}]))))

(def offsets (vec (take 7 (iterate #(+ % (* 2 132 32)) 0))))

(defn checks [run]
  {:audit (audit run)
   :orders (into (sorted-map)
                 (for [offset offsets]
                   [offset (sensitivity offset)]))})

(defn like-blank?
  "Does a nonempty letter always act like this world's fallback offline?
   With no world supplied the original game plays forward on a miss."
  ([rack] (like-blank? rack {}))
  ([rack {:keys [fallback] :or {fallback 1}}]
   (let [recipient (f/unpack (f/pack rack))]
     (and (seq recipient)
          (every? #(= fallback (or (:act (f/local recipient %)) fallback))
                  (vals f/inputs))))))

(defn envelopes [run]
  (into {}
        (for [s schools
              :let [racks (get-in run [:runs s :programs 192])
                    seats (filterv #(like-blank? (racks %) (original %)) (range (count racks)))
                    selected (set seats)
                    cases (filter #(selected (:seat %)) (hands original racks))]]
          [s {:seats seats :events (frequencies (mapcat :events cases))}])))

(defn control
  "Vary the offered service during fitting or the fallback throughout."
  [offset condition]
  (let [clock (f/agenda (subs @clock/strip offset))
        reverse? (#{:reverse :reverse-cut} condition)
        worlds (if reverse? (mapv #(assoc % :fallback -1) original) original)
        training (case condition
                   :toll (mapv #(assoc % :line (constantly {:bit 1 :tokens 0})) worlds)
                   (:reverse :reverse-cut) worlds)
        appointments (calendar (if (= condition :reverse-cut) :lend-cut :lend) clock)
        racks (mapv (fn [seat]
                      (:end (f/educate (training seat) seat :lend appointments [])))
                    (range (count worlds)))
        score (exam worlds racks :lend)]
    [(:cut score) (:joined score)]))

(defn controls [run]
  {:envelopes (envelopes run)
   :orders (into (sorted-map)
                 (for [offset offsets]
                   [offset (into {} (for [c [:toll :reverse :reverse-cut]]
                                      [c (control offset c)]))]))})

(defn verify
  "Use (verify :all) to repeat the later controls too."
  ([] (verify :first))
  ([how]
   (let [run @first-run]
     (and (= (:clock run) offers) (= run (results (:clock run)))
          (case how
            :first true
            :all (and (= [:ferry-checks (checks run)]
                         (save/read-record "examples/ferry/checks.edn"))
                      (= [:ferry-controls (controls run)]
                         (save/read-record "examples/ferry/controls.edn"))))))))

(defn wait-for
  "The clerk has sealed a part and completed the first crossing."
  [s seat near price]
  (assoc (f/depart (original seat) (pilot s seat) near {:price price :relief :lend})
         :seat seat :school s))

(defn land [here far]
  (f/finish (original (:seat here)) here far))

(defn page [trip] (mapv #(get-in trip [% :back 0]) [:near :far]))

(defn show [trip]
  {:page (page trip) :envelope (:parcel trip) :borrowed (some-> (:parcel trip) f/unpack)
   :call (some #(when (get-in trip [% :call]) %) [:near :far])
   :bill (:bill trip)})

(defn sixteen
  "Hold the far cue back. Both pilots have returned the first 9."
  [price]
  (mapv #(wait-for % 16 [1 1] price) [:private :lend]))

(defn polite
  "Use seat zero's fixed pilot on two cards, with the same two cues."
  ([] (polite [5 1]))
  ([far] (mapv #(routes (original %) (pilot :lend 0) [[1 1] far]) [0 16])))

(defn replacements
  "Count journeys where both need reverse, Q4 would give both answers,
   the near gate supplies one, and the far call supplies the other.
   Require different questions. Both cues were withheld from the pilot."
  [s]
  (let [racks (get-in @first-run [:runs s :programs 192])]
    (for [{:keys [route trips events seat]} (hands original racks)
          :when (and (:far-repaired events)
                     (apply not= (map first route))
                     (= -1 (get-in trips [:joined :near :act])
                        (get-in trips [:forced :near :call :bit])
                        (get-in trips [:joined :far :act])
                        (get-in trips [:joined :far :call :bit])))]
      [seat route])))

(defn help []
  (println "Seat 16. Both pilots have brought back the 9. One call remains.")
  (println "  (def here (sixteen 2))             (mapv :parcel here)")
  (println "  (mapv #(show (land % [5 1])) here)")
  (println "  (mapv #(show (land % [5 1])) (sixteen nil))")
  (println "  (mapv (comp page :joined) (polite))")
  (println "  (mapv (comp page :joined) (polite [1 1]))")
  (println "  (doc choose)                       (doc review)")
  (println "  (scores)                           (scores 144 :stay)")
  (println "  (replay :private 16 183 0)         (verify)")
  (println "  examples/ferry/README.md"))

(load-file "examples/ferry/review.clj")
