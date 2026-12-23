(ns ludens.agnesi
  "Two signed bytes meet at a hinge. Only the clerk keeps the sequence of contacts."
  (:require [ludens.neurons :as neurons]
            [ludens.envelope :as save]))

(defn reflect
  "The ideal reflection in the line through (4,x)."
  [x [a b]]
  (let [d (+ 16 (* x x)) c (- 16 (* x x)) s (* 8 x)]
    [(/ (+' (*' c a) (*' s b)) d) (/ (-' (*' s a) (*' c b)) d)]))

(defn- nearest [a b]
  (if (neg? a) (- (nearest (- a) b)) (quot (+ a (quot b 2)) b)))

(defn hinge
  "Round at the three shears. Each fixed setting remains its own inverse."
  [rule x [a b :as pair]]
  (if (= rule :ideal)
    (reflect x pair)
    (let [q (case rule :nearest nearest :truncate quot)
          u (unchecked-byte (+ a (q (* x b) 4)))
          v (unchecked-byte (- (q (* 8 x u) (+ 16 (* x x))) b))]
      [(unchecked-byte (- u (q (* x v) 4))) v])))

(defn check [{:keys [rule wires links settings plastic once spent keep bit] :as x}]
  (let [names (set (keys links))
        slot? #(and (nat-int? %) (< % (count wires)))
        link? #(and (vector? %) (= 2 (count %)) (every? slot? %) (apply not= %))]
    (when-not
     (and (#{:ideal :nearest :truncate} rule)
          (vector? wires) (seq wires)
          (every? (if (= rule :ideal) rational? #(and (integer? %) (<= -128 % 127))) wires)
          (map? links) (every? keyword? names) (every? link? (vals links))
          (= (count links) (count (set (map set (vals links)))))
          (map? settings) (= names (set (keys settings))) (every? #{3 -3 4 -4} (vals settings))
          (every? #(and (set? %) (every? names %)) [plastic once spent])
          (every? once spent)
          (or (nil? keep) (plastic keep))
          (or (nil? bit) (and keep (boolean? bit))))
      (throw (ex-info "Check the wires, hinges and appointments." {:position x})))
    x))

(defn network
  "One fixed socket order per unordered pair. Omit :plastic for a frozen network.
   A borrowed edge in :once is spent at its first contact. :keep names an optional
   witness to one old setting."
  [wires links settings options]
  (when-not (every? #{:rule :plastic :once :keep} (keys options))
    (throw (ex-info "Unknown instrument." {:options options})))
  (check (merge {:wires wires :links links :settings settings :rule :nearest
                 :plastic #{} :once #{} :spent #{} :keep nil :bit nil} options)))

(defn available [{:keys [links spent]}] (remove spent (keys links)))

(defn- lone
  "A split or a reunion offers the signal on its single occupied side."
  [before after]
  (let [in (remove zero? before) out (remove zero? after)]
    (case [(count in) (count out)]
      [1 2] (first in)
      [2 1] (first out)
      nil)))

(defn- learn [x pulse]
  ;; The old inclination, bit four of the pulse and its sign get one vote each.
  ;; Only the vote samples a rational signal as a byte in the ideal control.
  (let [fast (long (mod (bigint pulse) 256))]
    (* 4 (neurons/observe fast (neurons/sign (pos? x)) (pos? pulse)))))

(defn step
  "One contact, then its local lesson. No access to a goal, a route or an earlier
   receipt. Return [live-position clerk-receipt]."
  [{:keys [wires rule links settings plastic spent once keep] :as pos} edge]
  (when (or (not (contains? links edge)) (spent edge))
    (throw (ex-info "That contact isn't available." {:edge edge})))
  (let [[i j] (links edge)
        x (settings edge)
        before [(wires i) (wires j)]
        [a b :as after] (hinge rule x before)
        pulse (when (and (plastic edge) (= 3 (abs x))) (lone before after))
        learned? (some? pulse)
        y (if learned? (learn x pulse) x)
        record? (and learned? (= edge keep))]
    [(cond-> (assoc pos :wires (assoc wires i a j b))
       (once edge) (update :spent conj edge)
       learned? (assoc-in [:settings edge] y)
       record? (assoc :bit (pos? x)))
     (cond-> {:edge edge :input before :setting x :output after}
       learned? (assoc :lesson pulse :learned y)
       record? (assoc :kept (pos? x)))]))

(defn play [pos] {:start (check pos) :log [] :end pos})

(defn then [hand & edges]
  (reduce (fn [{:keys [end] :as g} edge]
            (let [[pos receipt] (step end edge)]
              (-> g (assoc :end pos) (update :log conj receipt))))
          hand edges))

(defn replay [{:keys [start log end]}]
  (when-not (vector? log)
    (throw (ex-info "Expected an ordered vector of contacts." {})))
  (let [ps (vec (reductions (fn [x receipt]
                              (let [[y actual] (step x (:edge receipt))]
                                (when-not (= actual receipt)
                                  (throw (ex-info "The contact differs." {:receipt receipt})))
                                y))
                            (check start) log))]
    (when-not (= end (peek ps))
      (throw (ex-info "The last position differs." {})))
    ps))

(defn through [hand n]
  (let [pos (nth (replay hand) n)]
    (assoc hand :log (subvec (:log hand) 0 n) :end pos)))

(defn save! [file hand]
  (replay hand)
  (save/write-record! file :agnesi hand))

(defn open-game [file]
  (let [[kind hand] (save/read-record file)]
    (when-not (= :agnesi kind)
      (throw (ex-info "Expected a game of Agnesi." {:kind kind})))
    (replay hand)
    hand))
