(require '[ludens.halfway :as h] '[ludens.clock :as clock])
(def start (h/ring [false false false] [true false false] 9))
(defn go [x n] (nth (iterate #(first (h/step %)) x) n))
(defn show [x] (mapv #(vector (:votes %) (:crossed %) (h/page %)) (h/replay (h/play x 6))))
(def joined (h/join start start))
(prn :round (show (assoc joined :caller :round)))
(prn :first (show start))
(prn :late (h/play (assoc start :timing :before) 4))
(defn bits [n] (mapv #(bit-test n %) (range 3)))
(doseq [t [:after :before]]
 (prn t)
 (doseq [k (range 16)]
   (let [gs (for [v (range 8) w (range 8)] (h/play (h/ring (bits v) (bits w) k {:timing t}) 64))]
     (prn k (frequencies (map #(if (:stopped %) (count (:log %)) :more) gs))))))
(doseq [x [start (h/turn joined 0) (assoc joined :caller :round)]]
  (let [a (go x 6) b (time (go a 196608))] (prn (= a b) a b)))
