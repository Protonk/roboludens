(ns ludens.fit)

(defn blank [width]
  (let [zeros (vec (repeat width 0))]
    {:adj (mapv #(assoc zeros % 1) (range width)) :det 1 :rhs zeros}))

(defn valid? [{:keys [adj det rhs] :as fit}]
  (let [n (if (vector? rhs) (count rhs) 0)
        line? #(and (vector? %) (= n (count %)) (every? integer? %))]
    (and (pos? n) (line? rhs) (integer? det) (pos? det)
         (vector? adj) (= n (count adj)) (every? line? adj)
         (or (> det 1) (= fit (blank n))))))

;; map stops at the shorter input. A vote must never disappear that way.
(defn- same-width! [xs ys]
  (when-not (= (count xs) (count ys))
    (throw (ex-info "The fit and the votes have different widths."
                    {:expected (count xs) :received (count ys)}))))

(defn- dot [xs ys]
  (same-width! xs ys)
  (reduce +' (map *' xs ys)))

(defn predict [{:keys [adj rhs]} x]
  (compare (dot (mapv #(dot % rhs) adj) x) 0))

;; The inverse is adj/det. Adding or removing one receipt is exact.
(defn- adjust [{:keys [adj det rhs]} x y change]
  (same-width! rhs x)
  (let [u (mapv #(dot % x) adj)
        d (+' det (*' change (dot u x)))]
    (when-not (pos? d)
      (throw (ex-info "No such answer in the fit." {:features x :reply y})))
    {:adj (mapv (fn [row a]
                  (mapv (fn [p b] (/ (-' (*' d p) (*' change a b)) det)) row u))
                adj u)
     :det d
     :rhs (mapv #(+' %1 (* change y %2)) rhs x)}))

(defn learn [fit x y]  (adjust fit x y  1))
(defn forget [fit x y] (adjust fit x y -1))
