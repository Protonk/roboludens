(ns ludens.halfway-test
  (:require [clojure.test :refer [deftest is]]
            [ludens.reader :as r]
            [ludens.halfway :as h]))

(defn bits [n mask] (mapv #(bit-test mask %) (range n)))

(deftest a-space
  (is (every? true?
              (for [x (range 256) slow [-1 1] card [\H \T] timing [:before :after]
                    :let [pulse (neg? slow)
                          {:keys [reply reader]} (h/hearing (r/reader x slow) card timing pulse)
                          expected (and (= timing :after) (= card \T))]]
                (= (h/reader expected) reader (h/reader (:yes reply)))))))

;; Independent arithmetic on the displayed objections. The public page
;; changes at the next seat exactly when vote and outgoing plug change
;; an odd number of times between them.
(defn agrees? [p]
  (let [d (h/objections p)
        [q log] (h/step p)]
    (if (empty? d)
      (nil? q)
      (let [i (:at log)
            next-seat (mod (inc i) (count (:votes p)))
            card (first (:tape p))
            yes (and (= card \T) (= :after (:timing p)))
            old ((:votes p) i)
            row (+ (if old 1 0) (if (= card \T) 2 0))
            turn (bit-test (:rule p) row)
            toggle (fn [s j] (if (s j) (disj s j) (conj s j)))
            result (cond-> (disj (set d) i)
                     (not= turn (not= old yes)) (toggle next-seat))]
        (and (= i (case (:caller p)
                    :ends (if (= card \H) (first d) (last d))
                    :round (or (last (filter #(<= % (:chair p)) d)) (last d))))
             (= yes ((:votes q) i))
             (= result (set (h/objections q))))))))

(deftest each-local-choice
  (is (every? agrees?
              (for [v (range 8) w (range 8) policy (range 16)
                    t ["H" "T"] at [:before :after]]
                (h/ring (bits 3 v) (bits 3 w) policy {:tape t :timing at}))))
  (is (every? true?
              (for [n [3 6] d (range 1 (bit-shift-left 1 n)) caller [:ends :round]
                    chair (range n) t ["H" "T"]
                    :let [p (h/ring (vec (repeat n false)) (bits n d) 9
                                    {:caller caller :tape t :chair chair})]]
                (agrees? p)))))

(def a (h/ring [true true false] [false false true] 9))

(deftest who-has-the-seventh
  (let [joined (h/join a a)
        regular (h/play joined 24)
        rotating (h/play (assoc joined :caller :round) 24)
        histories (mapv h/replay [regular rotating])]
    (is (= [0 3 4 1 2 5] (mapv :at (take 6 (:log regular)))))
    (is (= (take 6 (:log regular)) (take 6 (:log rotating))))
    (is (apply = (map #(mapv (fn [p] (dissoc p :chair :caller)) (take 7 %)) histories)))
    (is (= [3 0] (mapv #(get-in % [:log 6 :at]) [regular rotating])))
    (is (= 21 (count (:log regular))))
    (is (nil? (h/step (:end regular))))
    (is (= (h/page joined) (h/page (:end rotating))))
    (is (thrown? clojure.lang.ExceptionInfo (h/replay (assoc-in regular [:log 1 :at] 2))))
    (is (thrown? clojure.lang.ExceptionInfo (h/join a (:end regular))))))

(deftest the-repair-and-its-price
  (let [partners (for [v (range 8) w (range 8)
                       :let [p (h/ring (bits 3 v) (bits 3 w) 9)]
                       :when (= [0] (h/objections p))] p)
        pairs (for [p partners q partners] (h/join p q))]
    (is (= 64 (count pairs)))
    (is (= {0 32 21 32} (frequencies (map #(count (:log (h/play % 24))) pairs))))
    (is (every? #(= 1 (count (h/objections (h/turn % 3)))) pairs)))
  (let [early (assoc a :timing [:after :before :after])
        late (:end (h/play a 2))
        silent (:end (h/play early 2))
        once (assoc silent :timing :after)]
    (is (empty? (h/objections silent)))
    (is (:stopped (h/play (h/join silent late) 32)))
    (is (false? (:stopped (h/play (h/join once late) 32))))
    (is (false? (:stopped (h/play (assoc early :rule :coupled) 32)))))
  (is (thrown? clojure.lang.ExceptionInfo (h/ring [true] [false] 9)))
  (is (thrown? clojure.lang.ExceptionInfo (h/ring [true true] [true false] 16))))

(deftest the-silent-chair
  (let [finish (fn [votes plugs]
                 (h/play (h/ring votes plugs 9 {:caller :round
                                                :timing [:after :before :after]}) 2))
        x (finish [false false false] [true false false])
        y (finish [false false true] [false false true])
        left (assoc (:end x) :timing :after)
        right (assoc (:end y) :timing :after)
        g (h/play (h/join left right) 30)]
    (is (and (:stopped x) (:stopped y) (not= left right)))
    (is (= (:log x) (:log y)))
    (is (nil? (h/step (h/join left left))))
    (is (nil? (h/step (h/join right right))))
    (is (= (apply concat (repeat 5 [0 3 4 1 2 5])) (map :at (:log g))))))

(deftest the-mechanic
  (let [coupled (assoc a :rule :coupled)
        first-hearings (fn [x] (assoc (:end (h/play x 2)) :timing :after))
        left (first-hearings (assoc coupled :timing [:after :before :after]))
        right (first-hearings coupled)]
    (is (= [2] (h/objections left) (h/objections right)))
    (is (not= left right))
    (is (= (:end (h/play left 3)) (:end (h/play right 3))))
    (is (:stopped (h/play (h/join left right) 3)))))
