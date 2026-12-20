(ns ludens.neurons)

;; One byte in, eight simultaneous votes out. Bit zero is the low bit.
(defn fast? [fast] (and (nat-int? fast) (< fast 256)))

(defn tick [fast b]
  (let [b (bit-and 255 b)
        previous (bit-and 255 (bit-or (bit-shift-left fast 1) (bit-shift-right fast 7)))
        adjacent (bit-or (bit-shift-right b 1) (bit-shift-left (bit-and b 1) 7))]
    (bit-or (bit-and previous b) (bit-and previous adjacent) (bit-and b adjacent))))

(defn sign [yes] (if yes 1 -1))
(defn vote [fast i] (sign (bit-test fast i)))
(defn feedback [fast] (vote fast 4))

(defn observe [fast slow yes]
  (sign (pos? (+ slow (feedback fast) (sign yes)))))

(defn raised? [fast]
  (pos? (+ (vote fast 0) (vote fast 2) (vote fast 6))))

(defn features [fast slow]
  (conj (mapv #(vote fast %) (range 8)) slow 1))

(defn answer? [fast slow forecast]
  (pos? (+ (vote fast 1) (vote fast 3) (vote fast 5) (vote fast 7)
           slow (* 2 forecast))))
