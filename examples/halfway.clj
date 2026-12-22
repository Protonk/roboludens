(ns halfway
  "From the root, ./play examples/halfway.clj [new-directory].
   See examples/halfway.md for the wager, the two callers and the receipts."
  (:require [clojure.edn :as edn]
            [clojure.java.io :as io]
            [ludens.clock :as clock]
            [ludens.halfway :as h]))

(defn bits [x] (mapv #(bit-test x %) (range 3)))

;; No elimination or reseating during a run. Include the silent openings.
(defn contest [timing]
  (mapv (fn [rule]
          (vec (for [v (range 8) w (range 8)]
                 (h/play (h/ring (bits v) (bits w) rule {:timing timing}) 64))))
        (range 16)))
(defn survivors [ts]
  (mapv #(count (remove :stopped %)) ts))

;; A copy of a three-seat ring taken in mid-motion. Seat 0 is due.
;; The previous three letters supplied the votes. Prepare exactly one
;; objection. Nobody gets to inspect this construction while playing.
(defn halfway [phase rule]
  (let [t @clock/strip
        v (mapv #(= \T (nth t (mod % (count t)))) (range (- phase 3) phase))
        w (mapv not= v [(v 2) (v 0) (v 1)])]
    (h/turn (h/ring v w rule {:phase phase}) 0)))
(def a (halfway 0 9))
(def b (halfway 0 9))
(def ordinary (h/join a b))
(def turned (h/turn ordinary 3))
(def rotating (assoc ordinary :caller :round))
(defn walk [p n] (:end (h/play p n)))

;; All pairs with a single objection at 0 on each side. A prefix of
;; 24 hearings is enough to see both sorts of ending on this deal.
(def partners
  (vec (for [v (range 8) w (range 8)
             :let [p (h/ring (bits v) (bits w) 9)]
             :when (= [0] (h/objections p))]
         p)))
(defn weddings []
  (vec (for [l partners r partners
             :let [joined (h/join l r)]]
         {:left l :right r :plain (h/play joined 24)
          :one (h/play (h/turn joined 3) 24)
          :both (h/play (h/turn (h/turn joined 3) 0) 24)
          :round (h/play (assoc joined :caller :round) 24)})))

;; On the one-objection orbit, after three hearings the earlier speaker
;; at i is i-3. Find the longest circular omission of each table entry.
(defn omissions [t]
  (let [n (count t)
        row (fn [i] (+ (if (= \T (nth t i)) 2 0)
                       (if (= \T (nth t (mod (- i 3) n))) 1 0)))
        positions (group-by row (range n))]
    (mapv (fn [j]
            (let [xs (positions j)
                  [gap last-at] (apply max-key first
                                       (map #(vector (- %2 %1) %1) xs
                                            (concat (rest xs) [(+ n (first xs))])))]
              {:row j :count (count xs) :start (mod (inc last-at) n)
               :agree (dec gap) :rule (bit-flip 9 j)}))
          (range 4))))

;; Save two histories with identical visible pages even when a single
;; observation changes both the reader and the two neighbouring wires.
(defn appointment [table timing]
  (let [prefix (h/play (assoc a :rule table) 1)
        test (h/play (assoc (:end prefix) :timing timing) 1)
        tail (h/play (assoc (:end test) :timing :after) 5)]
    {:prefix prefix :test test :tail tail}))

;; One early arrival at the second reader, before the splice. Both
;; circles spend the same H and T. Neither waits for the other to stop.
(defn visit [p condition]
  (let [hearing (h/play (cond-> p
                          (not= condition :usual)
                          (assoc :timing [:after :before :after])) 2)]
    {:condition condition :game hearing
     :ready (cond-> (:end hearing) (= condition :once) (assoc :timing :after))}))

(defn meet [l r x y]
  (let [left (visit l x) right (visit r y)
        together (h/join (:ready left) (:ready right))]
    {:left left :right right :together (h/play together 32)}))

(defn meetings
  ([x y] (meetings x y 9))
  ([x y rule]
   (vec (for [l partners r partners]
          (meet (assoc l :rule rule) (assoc r :rule rule) x y)))))

;; These openings differ only at the reader who never speaks and
;; in the interpretation of the two leads touching that reader.
(def silence
  (let [left (h/ring [false false false] [true false false] 9 {:caller :round})
        right (h/ring [false false true] [false false true] 9 {:caller :round})]
    (meet left right :once :once)))

;; Store every hearing without printing the same sentence 196608 times.
;; Letter j indexes an event without :phase. The phase advances once
;; per recorded event from the given starting position.
(def alphabet "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789")
(defn record [p n]
  (let [s (StringBuilder.)]
    (loop [pos p index {} events []]
      (if-let [[next-pos event] (and (< (.length s) n) (h/step pos))]
        (let [entry (dissoc event :phase)
              k (get index entry (count events))]
          (.append s (.charAt ^String alphabet k))
          (if (= k (count events))
            (recur next-pos (assoc index entry k) (conj events entry))
            (recur next-pos index events)))
        {:start p :end pos :events events :sequence (str s)
         :stopped (empty? (h/objections pos))}))))

(defn check-record [{:keys [start end events sequence stopped]}]
  (loop [p start i 0]
    (if (= i (count sequence))
      (do (assert (= p end))
          (assert (= stopped (empty? (h/objections p))))
          p)
      (let [[there e] (h/step p)
            k (.indexOf ^String alphabet (int (nth sequence i)))]
        (assert (= e (assoc (events k) :phase (:phase p))))
        (recur there (inc i))))))

(defn store! [folder name data]
  (when folder
    (let [file (io/file folder (str name ".edn"))]
      (when-not (.createNewFile file)
        (throw (ex-info "Already saved." {:file file})))
      (spit file (pr-str data))
      (assert (= data (edn/read-string (slurp file))))))
  data)

(defn run [folder]
  (when (and folder (not (.mkdir (io/file folder))))
    (throw (ex-info "Choose a fresh directory." {:folder folder})))
  (store! folder "tape" @clock/strip)
  (doseq [timing [:after :before]]
    (let [trials (contest timing)]
      (prn timing :playing-at-64 (survivors trials))
      (doseq [[rule games] (map-indexed vector trials)]
        (store! folder (str (name timing) "-" rule) games))))
  (let [matches (store! folder "joins" (weddings))]
    (doseq [style [:plain :one :both :round]]
      (prn style (frequencies (for [x matches :let [g (style x)]]
                                (if (:stopped g) (count (:log g)) :still-playing))))))
  (doseq [[x y] [[:usual :usual] [:once :usual] [:usual :once]
                 [:once :once] [:always :usual]]]
    (let [matches (store! folder (str (name x) "-" (name y)) (meetings x y))]
      (prn [x y] (frequencies (for [{g :together} matches]
                                (if (:stopped g) (count (:log g)) :still-playing))))))
  (let [protected (store! folder "mechanic" (meetings :once :usual :coupled))]
    (assert (every? #(not-any? (fn [side] (get-in % [side :game :stopped])) [:left :right])
                    protected))
    (assert (every? #(get-in % [:together :stopped]) protected))
    (prn :coupled (frequencies (map #(count (get-in % [:together :log])) protected))))
  (store! folder "silence" silence)
  (assert (= (get-in silence [:left :game :log]) (get-in silence [:right :game :log])))
  (doseq [[label p] [["left" a] ["right" b] ["joined" ordinary]
                     ["turned" turned] ["round" rotating]
                     ["two-silences" (get-in silence [:together :start])]
                     ["one-space" (get-in (meet a b :once :usual) [:together :start])]]]
    (let [game (store! folder label (h/play p 24))]
      (prn label (mapv :at (:log game)) (h/page (:end game)))
      (when-not (:stopped game)
        (let [start (walk p 6)
              lap (store! folder (str label "-return")
                          (record start (* 3 (count @clock/strip))))]
          (assert (= start (:end lap)))
          (prn :exact-return (count (:sequence lap)))))))
  (doseq [{:keys [row rule start agree] :as gap} (omissions @clock/strip)]
    (let [winner (record (halfway start 9) (inc agree))
          loser (record (halfway start rule) (inc agree))]
      (assert (and (:stopped loser) (not (:stopped winner))))
      (let [prefix (fn [{:keys [events sequence]}]
                     (mapv #(events (.indexOf ^String alphabet (int %))) (take agree sequence)))]
        (assert (= (inc agree) (count (:sequence loser))))
        (assert (= (prefix winner) (prefix loser)))
        (assert (= (dissoc (walk (:start winner) agree) :rule)
                   (dissoc (walk (:start loser) agree) :rule))))
      (prn :omission gap)
      (store! folder (str "missing-" row) [winner loser])))
  (doseq [rule [9 :coupled] timing [:before :after]]
    (let [g (appointment rule timing)]
      (prn :pulse rule timing :stopped (get-in g [:tail :stopped]))
      (store! folder (str "pulse-" (if (= rule 9) "9" "coupled") "-" (name timing)) g))))

(run (first *command-line-args*))

(comment
  (h/step a)
  (mapv h/page (h/replay (h/play ordinary 24)))
  (h/play (h/turn (walk ordinary 6) 0) 12))
