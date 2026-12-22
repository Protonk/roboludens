(ns ludens.agnesi-test
  (:require [clojure.test :refer [deftest is testing]]
            [ludens.agnesi :as w])
  (:import [clojure.lang ExceptionInfo]))

(load-file "examples/agnesi.clj")
(alias 'a 'agnesi)

(deftest a-fixed-hinge-is-its-own-inverse
  (doseq [rule [:nearest :truncate] x [3 -3 4 -4]]
    (testing (str rule " at " x)
      (is (nil? (first (for [i (range -128 128) j (range -128 128)
                             :let [p [i j] q (w/hinge rule x p)]
                             :when (or (not= p (w/hinge rule x q))
                                       (and (= x 4) (not= q [j i]))
                                       (and (= x -4) (not= q (mapv #(unchecked-byte (- %)) [j i]))))]
                         [p q]))))))
  (doseq [x [3 -3 4 -4]]
    ;; A single use of a bridge into an empty component leaves something there.
    (is (every? true? (for [z (remove zero? (range -128 128))]
                        (and (not (zero? (second (w/hinge :nearest x [z 0]))))
                             (not (zero? (first (w/hinge :nearest x [0 z]))))))))))

(deftest the-third-contact
  (let [[p m] (mapv (comp w/replay a/back) [a/plus a/minus])]
    (is (= [false false false true true true] (mapv = p m)))
    (is (not= (:log a/plus) (:log a/minus)))
    (is (= [25 25] (mapv :lesson (filter :learned (:log a/minus)))))
    (is (= {:a 4 :b 4 :c -4} (:settings (p 3))))
    (is (= [[25 0 0] [7 24 0] [0 24 -7] [0 0 25] [0 25 0] [25 0 0]]
           (mapv :wires p)))
    (is (= [[25 0 0] [7 -24 0] [0 -24 -7] [0 0 25] [0 25 0] [25 0 0]]
           (mapv :wires m)))
    (is (thrown? ExceptionInfo (w/then a/plus :c)))
    (is (= (a/back a/minus) (w/then (w/through a/minus 1) :c :b :b :a)))
    (is (= #{[25 0 0] [0 25 0] [0 0 25]}
           (set (map :wires (a/reachable (peek m))))))))

(deftest every-way-home
  (doseq [x [3 -3] [pulse counts] [[25 [65 25 13 3]] [9 [3 31 51 3]] [75 [329 566 123 3]]]]
    (let [rows (a/census x pulse)]
      (is (= counts (mapv :positions rows)))
      (is (= [false false false true] (mapv :possible? rows)))
      (doseq [{:keys [plastic]} rows]
        (is (= [0 0 pulse] (:wires (:end (a/away (a/deal x {:pulse pulse :plastic plastic})))))))))
  (is (= [[23 -7 -7] [24 0 -7] [24 -7 0] [25 0 0]] (mapv :after-ba (a/census))))
  (is (thrown? ExceptionInfo (a/reachable (:end (a/away (a/deal 3 {:rule :ideal})))))))

(deftest nobody-tells-it-to-turn
  (doseq [x [3 -3] pulse [9 25 75]]
    (let [g (a/wind (a/deal x {:pulse pulse}) 12)
          ps (w/replay g)]
      (is (= g (a/wind (w/through g 3) 9)))
      (is (= [:a :c :b :a :b :a :b :a :b :a :b :a] (mapv :edge (:log g))))
      (is (= [0 6 7 12] (keep-indexed #(when (= [pulse 0 0] (:wires %2)) %1) ps)))
      (is (not= (ps 0) (ps 6)))
      (is (= (ps 6) (ps 12)))))
  (is (thrown? ExceptionInfo (a/wind a/plus -1))))

(deftest keep-the-bridge-and-reverse-the-instructions
  (doseq [x [3 -3] rule [:ideal :nearest]]
    (let [turn #(a/away (a/deal x {:plastic % :once #{} :rule rule}))
          reverse-contacts #(w/then % :b :c :a)
          cold (turn #{}) warm (turn #{:a :b})]
      (is (= (a/path cold) (a/path warm)))
      (is (= (reverse (a/path cold)) (drop 3 (a/path (reverse-contacts cold)))))
      (is (= [[0 0 25] [0 25 0] [0 25 0] [25 0 0]]
             (drop 3 (a/path (reverse-contacts warm)))))
      (is (every? a/home? (map reverse-contacts [cold warm])))))
  (is (= 6 (count (a/reachable (:end (a/away (a/deal 3 {:once #{}}))))))))

(deftest the-ideal-obstruction
  (doseq [x [3 -3] plastic [#{} #{:a} #{:b} #{:a :b}]]
    (let [turn (:end (a/away (a/deal x {:rule :ideal :plastic plastic})))
          {a :a b :b} (:settings turn)
          value (fn [[u v w]] (+ (* 16 u) (* 4 a v) (* a b w)))]
      (is (= (= plastic #{:a :b}) (= (value [25 0 0]) (value (:wires turn)))))
      ;; Check the two linear maps on a basis, at their fixed return settings.
      (doseq [edge [:a :b] p [[1 0 0] [0 1 0] [0 0 1]]]
        (let [[q _] (w/step (assoc turn :wires p) edge)]
          (is (= (value p) (value (:wires q)))))))))

(deftest one-bit-in-the-pulse
  (is (= 16 (bit-xor 25 9)))
  (doseq [pulse [9 75] rule [:ideal :nearest]]
    (let [[p m] (mapv #(a/trip (a/deal % {:pulse pulse :rule rule})) [3 -3])]
      (is (every? a/home? [p m]))
      (is (= [0 0 pulse] ((a/path p) 3) ((a/path m) 3)))
      (is (= [0 (- pulse) 0] ((a/path m) 4)))
      (is (= [0 pulse 0] ((a/path p) 4)))
      (doseq [game [p m]
              :let [home (:end game)
                    [out in] (a/retrace home (pos? (get-in home [:settings :a])))]]
        (is (= (reverse (a/path game)) (concat (a/path out) (rest (a/path in))))))
      (is (= [{:a 4 :b 4 :c -4} {:a -4 :b -4 :c -4}]
             (mapv (comp :settings :end) [p m]))))))

(deftest the-matching-convention-and-the-rounding-rule-cost-something
  (doseq [x [3 -3] bridge [4 -4] pulse [25 -25] rule [:nearest :ideal]]
    (let [opts {:pulse pulse :bridge bridge :rule rule}
          g (a/trip (a/deal x opts))]
      (is (a/home? g))
      (is (= (:end g) (:end (a/trip (a/deal (- x) opts)))))
      (is (false? (a/home? (a/trip (a/deal x (assoc opts :b (if (pos? bridge) x (- x))))))))))
  (let [g (a/hands "stray")]
    (is (= [0 1 25] (get-in g [:end :wires])))
    (is (= [24 0 -7] (get-in (a/back g) [:end :wires])))
    (is (nil? (:learned (peek (:log g)))))))

(deftest the-mechanic-has-no-access-to-the-clerk
  (is (thrown? ExceptionInfo (a/retrace (:end (a/back a/plus)))))
  (doseq [x [3 -3] bridge [4 -4] pulse [25 -25]]
    (let [g (a/trip (a/deal x {:keep :a :bridge bridge :pulse pulse}))
          home (:end g)
          [out in] (a/retrace home)
          [_ wrong] (a/retrace home (not (:bit home)))]
      (is (= (pos? x) (:bit home)))
      (is (= (reverse (a/path g)) (concat (a/path out) (rest (a/path in)))))
      (is (not= (a/path in) (a/path wrong)))
      (is (= [pulse 0 0] (peek (a/path in)) (peek (a/path wrong)))))))

(deftest leave-both-pages
  (doseq [[id game] a/hands]
    (is (= game (w/open-game (str "examples/agnesi/" id ".edn")))))
  (is (thrown? ExceptionInfo (w/replay (assoc-in a/minus [:log 0 :lesson] -25))))
  (is (thrown? ExceptionInfo (w/replay (assoc-in a/plus [:end :spent] #{}))))
  (is (thrown? ExceptionInfo (w/network [25 0] {:a [0 1] :b [1 0]} {:a 3 :b -3} {})))
  (is (thrown? ExceptionInfo (w/network [128 0] {:a [0 1]} {:a 4} {}))))
