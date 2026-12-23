(ns ludens.lending
  "An Agnesi hinge with four signed switches. The clerk can exchange any
   subset of B after both surveys and before either return."
  (:require [ludens.agnesi :as w]
            [ludens.neurons :as n]))

(def schedules
  ;; Low bit first. Omitted turns in the block of 24 are always solitary.
  {:alone [] :whole [15 15 15] :fixed [3 12 3 12 3 12]
   :pairs [3 12 5 10 9 6] :odd [1 14 5 10 9 6]
   :singles [1 2 4 8 1 2 4 8 1 2 4 8]})

(defn block [school]
  (let [loans (if (keyword? school) (schedules school) school)]
    (when-not (and (vector? loans) (<= (count loans) 24)
                   (every? #(and (nat-int? %) (< % 16)) loans))
      (throw (ex-info "Supply up to 24 four-bit masks." {:school school})))
    (into loans (repeat (- 24 (count loans)) 0))))

(defn- features [old pulse]
  [(n/sign (pos? old)) (n/feedback (bit-and pulse 255)) (n/sign (pos? pulse)) 1])

(def questions (vec (for [p [9 -9 25 -25] old [3 -3]] (features old p))))

(defn- card? [x]
  (and (map? x) (keyword? (:reader x)) (string? (:instruction x))
       (vector? (:answers x)) (= 8 (count (:answers x)))
       (every? #(and (nat-int? %) (< % 16)) (:answers x))))

(defn- reverse? [[a b c d] [old feedback sign bias]]
  (<= (+ (* a old) (* b feedback) (* c sign) (* d bias)) 0))

(defn- switches [weights old pulse]
  (let [x (features old pulse)]
    (if (map? weights)
      (nth (:answers weights) (.indexOf questions x))
      (reduce-kv (fn [bits i row] (if (reverse? row x) (bit-set bits i) bits)) 0 weights))))

(defn- direction [bits] (if (odd? (Integer/bitCount bits)) -4 4))

(defn- row? [r]
  (and (vector? r) (= 4 (count r)) (every? #(and (integer? %) (<= -8 % 7)) r)))

(defn- weights? [w]
  (or (card? w) (and (vector? w) (= 4 (count w)) (every? row? w))))

(defn survey
  "A full independent survey. The clerk sets the learned direction after
   the old hinge has acted. The plasticity in the original game is disabled."
  [weights pulse bridge old]
  (when-not (weights? weights)
    (throw (ex-info "Supply a full instruction card or four rows of four signed four-bit weights." {})))
  (let [start (w/network [pulse 0 0] {:a [0 1] :b [1 2] :c [2 0]}
                         {:a old :b (if (neg? bridge) old (- old)) :c bridge}
                         {:once #{:c}})
        [x a] (w/step start :a)
        left (switches weights old (first (:input a)))
        [y c] (w/step (assoc-in x [:settings :a] (direction left)) :c)
        [z b] (w/step y :b)
        right (switches weights (:setting b) (second (:output b)))]
    (when-not (and (= 3 (abs old)) (= 4 (abs bridge))
                   (every? (comp not zero?) (:output a))
                   (every? (comp not zero?) (:input b))
                   (= [0 0 (if (neg? bridge) pulse (- pulse))] (:wires z)))
      (throw (ex-info "This deal needs a split and a reunion." {:start start})))
    {:start start :log [(assoc a :switches left) c (assoc b :switches right)]
     :end {:weights weights :a left :b right
           :triangle (assoc-in z [:settings :b] (direction right))}}))

(defn exchange
  "Swap the selected switches. No weights travel and no switches are copied."
  [[p q] mask]
  (when-not (and (nat-int? mask) (< mask 16))
    (throw (ex-info "A loan takes a four-bit mask." {:mask mask})))
  (let [delta (bit-and mask (bit-xor (:b p) (:b q)))]
    (mapv (fn [x]
            (let [b (bit-xor (:b x) delta)]
              (-> x (assoc :b b) (assoc-in [:triangle :settings :b] (direction b)))))
          [p q])))

(defn- move [live mask edges]
  (let [borrowed (exchange live mask)
        trips (mapv #(apply w/then (w/play (:triangle %)) edges) borrowed)]
    {:start live :mask mask :borrowed borrowed :returns trips
     :end (mapv #(assoc %1 :triangle (:end %2)) borrowed trips)}))

(defn hand
  "Each item in olds is 3 or -3. The clerk keeps both surveys, the loan
   and both playable returns, including the two banks of switches."
  [left right pulse bridge olds mask]
  (when-not (= 2 (count olds))
    (throw (ex-info "Supply both departures." {:olds olds})))
  (let [surveys (mapv #(survey %1 pulse bridge %2) [left right] olds)
        trip (move (mapv :end surveys) mask [:b :a])]
    (assoc trip :surveys surveys
           :home (mapv #(= [pulse 0 0] (:wires (:end %))) (:returns trip)))))

(defn ask
  "After arriving home, exchange the selected switches again. Run A B,
   observe the far wires, and run B A. Uses only the live pair."
  [live mask]
  (let [out (move live mask [:a :b])
        back (move (:end out) 0 [:b :a])]
    {:out out :answer (mapv #(get-in % [:triangle :wires 2]) (:end out))
     :back back :end (:end back)}))

;; Pack the answers to the eight possible local questions in one byte per
;; switch. This is a clerk's shortcut for independent trials, never memory
;; delivered to the player. Changing old flips index bit 0. Negating both
;; inputs (the positive bridge) flips index bits 0 and 1.
(defn- row-byte [weights]
  (reduce-kv (fn [bits i x] (if (reverse? weights x) (bit-set bits i) bits))
             0 questions))

(defn- switch-bytes [weights]
  (if (map? weights)
    (mapv (fn [i] (reduce-kv (fn [bits k answer]
                               (if (bit-test answer i) (bit-set bits k) bits))
                             0 (:answers weights)))
          (range 4))
    (mapv row-byte weights)))

(defn table [weights]
  (let [[a b c d] (switch-bytes weights)
        ab (bit-xor a b) ac (bit-xor a c) bc (bit-xor b c)
        abc (bit-xor ab c)]
    [0 a b ab c ac bc abc d (bit-xor a d) (bit-xor b d) (bit-xor ab d)
     (bit-xor c d) (bit-xor ac d) (bit-xor bc d) (bit-xor abc d)]))

(defn- flip-old ^long [^long x]
  (bit-or (bit-shift-left (bit-and x 85) 1) (bit-shift-right (bit-and x 170) 1)))

(defn- flip-both ^long [^long x]
  (let [y (flip-old x)]
    (bit-or (bit-shift-left (bit-and y 51) 2) (bit-shift-right (bit-and y 204) 2))))

(defn- errors ^long [t]
  (let [x (long (t 15))]
    (bit-xor 255 x (flip-both x))))

(defn- wrong ^long [^long err ^long delta]
  ;; Negative bridge needs agreement. Positive bridge needs opposite signs.
  (+ (Integer/bitCount delta) (Integer/bitCount (bit-xor err delta))))

(defn misses
  "Failed returns of the left seat in the 32 deals for one mask and partner."
  [t u mask]
  (let [a (long (t mask)) b (long (u mask)) e (errors t)]
    (+ (wrong e (bit-xor a b)) (wrong e (bit-xor a (flip-old b))))))

(defn- score [t others counts]
  (reduce (fn [total [mask times]]
            (+ total (* times (if (zero? mask)
                                (* (count others) 2 (Integer/bitCount (errors t)))
                                (reduce + (map #(misses t % mask) others))))))
          0 counts))

(defn- row [^java.util.Random rng]
  (mapv (fn [_] (- (.nextInt rng 16) 8)) (range 4)))

(defn start [seed size]
  (when-not (and (int? seed) (pos-int? size) (> size 1))
    (throw (ex-info "Supply an integer seed and at least two seats." {})))
  (let [rng (java.util.Random. seed)]
    {:seed seed :step 0
     :seats (mapv (fn [_] (mapv (fn [_] (row rng)) (range 4))) (range size))}))

(defn offer
  "Replaceable clock. Seed and step fix the offer independently of the school."
  [{:keys [step seed seats]}]
  (let [rng (java.util.Random. (unchecked-add (long seed)
                                              (unchecked-multiply -7046029254386353131 (inc (long step)))))
        i (.nextInt rng 4)
        j (mod (+ i 1 (.nextInt rng 3)) 4)
        indices (case (.nextInt rng 3) 0 [i] 1 [i j] 2 [0 1 2 3])]
    {:seat (mod step (count seats))
     :proposal (mapv (fn [k] [k (row rng)]) indices)
     :tie (.nextBoolean rng)}))

(defn- consider [pos tables counts {:keys [seat proposal tie] :as supply}]
  (when-not (and (nat-int? seat) (< seat (count tables)) (boolean? tie)
                 (if (map? (get-in pos [:seats seat]))
                   (card? proposal)
                   (and (vector? proposal)
                        (every? (fn [[i r]] (and (nat-int? i) (< i 4) (row? r))) proposal))))
    (throw (ex-info "Check the offer." {:offer supply})))
  (let [before ((:seats pos) seat)
        after (if (map? proposal) proposal (reduce (fn [w [k r]] (assoc w k r)) before proposal))
        candidate (table after)
        others (into (subvec tables 0 seat) (subvec tables (inc seat)))
        a (score (tables seat) others counts)
        b (score candidate others counts)
        accept (or (< b a) (and (= a b) tie))]
    [(cond-> (update pos :step inc) accept (assoc-in [:seats seat] after))
     (if accept (assoc tables seat candidate) tables)
     (assoc supply :at (:step pos) :misses [a b] :accepted accept)]))

(defn educate
  "One comparison at a time, same neighbours for both attempts. The clerk
   announces two error counts before the seat decides. A pass visits every seat."
  ([pos school passes] (educate pos school passes offer))
  ([pos school passes clock]
   (when-not (and (nat-int? passes) (nat-int? (:step pos))
                  (< 1 (count (:seats pos))) (every? weights? (:seats pos)))
     (throw (ex-info "Check the class and number of passes." {})))
   (let [schedule (block school) counts (frequencies schedule)
         n (* (count (:seats pos)) passes)]
     (loop [p pos tables (mapv table (:seats pos)) log []]
       (if (= n (count log))
         {:start pos :block schedule :log log :end p}
         (let [[q ts event] (consider p tables counts (clock p))]
           (recur q ts (conj log event))))))))

(defn replay
  "Check the supply and the two scores. Stop after any comparison to
   continue under a different schedule, even in the middle of a pass."
  ([run] (replay run (count (:log run))))
  ([{:keys [start log end] :as run} n]
   (let [counts (frequencies (block (:block run)))]
     (loop [p start ts (mapv table (:seats start)) events (seq (subvec log 0 n))]
       (if-let [e (first events)]
         (let [[q us actual] (consider p ts counts (select-keys e [:seat :proposal :tie]))]
           (when-not (= e actual)
             (throw (ex-info "The comparison differs." {:event e})))
           (recur q us (next events)))
         (do
           (when (and (= (count log) n) (not= p end))
             (throw (ex-info "The final class differs." {})))
           p))))))

(defn- marks [t masks]
  (reduce (fn [seen m] (bit-or seen (bit-xor (t m) (flip-old (t m))))) 0 masks))

(defn- distinguishable [mark]
  ;; B gets either the same question as A or its double reversal.
  (/ (+ (Integer/bitCount mark) (Integer/bitCount (bit-or mark (flip-both mark)))) 16))

(defn- average [xs] (/ (reduce + xs) (count xs)))

(defn- measure [t]
  (let [all (marks t [1 2 4 8])
        sign (marks t [15])]
    {:unaided (- 1 (/ (Integer/bitCount (errors t)) 16))
     :distinct (distinguishable all)
     :wire (distinguishable sign)
     :together (distinguishable (reduce bit-and (map #(marks t [%]) [1 2 4 8])))}))

(defn inspect
  "Hold weights fixed. Vary just the opening sign, before any exchange."
  [pos]
  (let [rows (map (comp measure table) (:seats pos))]
    (into {} (for [k (keys (first rows))] [k (average (map k rows))]))))

(defn transfer
  "Exact return rate for every ordered pair of distinct seats. Supply
   another class as the third argument for a first encounter."
  ([pos masks] (transfer pos masks nil))
  ([pos masks strangers]
   (let [ts (mapv table (:seats pos))
         us (if strangers (mapv table (:seats strangers)) ts)]
     (- 1 (/ (average (for [i (range (count ts)) j (range (count us))
                            :when (or strangers (not= i j)) m masks]
                        (misses (ts i) (us j) m))) 32)))))
