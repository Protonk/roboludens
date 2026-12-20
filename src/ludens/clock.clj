(ns ludens.clock)

;; TABANRNG. Enclose 2^bits atanh(1/n) by summing the odd powers.
(defn- bounds [n bits]
  (loop [power (quot (.shiftLeft java.math.BigInteger/ONE bits) n)
         k 1, lower 0N]
    (if (zero? power)
      [lower (+ lower (quot k 2) 2)]
      (recur (quot power (* n n)) (+ k 2) (+ lower (quot power k))))))

(defn decisions [length bits]
  (when-not (and (nat-int? length) (pos-int? bits))
    (throw (ex-info "Supply a count and a positive precision." {})))
  (let [[a b] (bounds 5 bits)
        [c d] (bounds 3 bits)]
    ;; log2(3/2) lies between a/d and b/c. Spend only agreed cuts.
    (loop [x a, y (- d a), u b, v (- c b), strip (StringBuilder.)]
      (cond
        (= length (.length strip)) (str strip)
        (>= x y) (recur (- x y) y (- u v) v (.append strip \H))
        (< u v)  (recur x (- y x) u (- v u) (.append strip \T))
        :else    (throw (ex-info "The bounds disagree. Increase precision."
                                 {:at (.length strip)}))))))

(def strip (delay (decisions 65536 16384)))

(defn start [players]
  {:players players :beat 0 :cursor 0 :issued 0 :parcel nil :travelling false})

(defn advance [{:keys [beat cursor] :as clock} tape ticks]
  (when-not (nat-int? ticks)
    (throw (ex-info "Advance by a whole number of ticks." {:ticks ticks})))
  (let [^String tape (or tape @strip)
        end (+ beat ticks)]
    (loop [i beat, k cursor]
      (if (= i end)
        (assoc clock :beat i :cursor k)
        (recur (inc i) (+ k (if (= \H (.charAt tape (mod i (.length tape)))) 1 2)))))))
