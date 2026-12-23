(ns ludens.exchange
  (:require [ludens.reader :refer [sign]]
            [ludens.text :as text]))

(defn rows [game n]
  (mapv #(text/cut text/words (% n)) (:books game)))

(defn- carry [players before strips cursor]
  (vec (for [seat [0 1]
             :let [old (before seat)
                   now (:slow (players seat))
                   book (mod (+ cursor seat) 3)
                   strip (strips book)]
             :when (not= old now)]
         {:seat seat :book book :old old :new now
          :reversed (neg? old) :distinct (not= strip (reverse strip))})))

(defn- held [{[b _ k] :at width :width} book places]
  (when (= b book)
    (not-empty (vec (for [i places :when (<= k i (dec (+ k width)))] [b i])))))

(defn rotate-rows
  "Follow the incoming words or their origins. Skip a held place on the way."
  [rows {:keys [starts width direction carried fixed]}]
  (let [turns (set (map :book (filter :reversed carried)))
        fixed (set fixed)
        source (fn [[book k]]
                 (let [b (mod (- book direction) 3)
                       i (- k (starts book))]
                   [b (+ (starts b) (if (turns b) (- width 1 i) i))]))]
    (reduce (fn [out to]
              (let [from (source to)
                    ;; Only one book can be held. Its incoming copy goes on to the next.
                    from (if (fixed from) (source from) from)]
                (assoc-in out to (get-in rows from))))
            rows
            (for [b (range 3), i (range width)
                  :let [to [b (+ (starts b) i)]]
                  :when (not (fixed to))]
              to))))

(defn swap-neighbors [row k]
  (let [j (mod (inc k) (count row))]
    (assoc row k (row j) j (row k))))

(defn rotate [game n i offer reply before & [hold]]
  (let [cursor (get-in game [:clock :cursor])
        pages (rows game n)
        width (apply min (+ (:heard offer) (:heard reply)) (map count pages))
        direction (sign (:yes offer))
        starts (mapv (fn [page]
                       (let [last-place (- (count page) width)
                             offset (mod (+ cursor i) (inc last-place))]
                         (if (:yes reply) offset (- last-place offset))))
                     pages)
        b (first (:at hold))
        fixed (when hold
                (held hold b (range (starts b) (+ (starts b) width))))
        move (cond-> {:starts starts :width width :direction direction}
               fixed (assoc :fixed fixed)
               before (assoc :carried
                             (carry (get-in game [:clock :players]) before
                                    (mapv #(subvec %1 %2 (+ %2 width)) pages starts) cursor)))
        land (fn [book row] (update book n #(text/render text/words % row)))]
    [(update game :books #(mapv land % (rotate-rows pages move))) move]))

(defn- walk [game n pages]
  (let [marks (or (:bookmarks game) (vec (repeat (count (:source game)) [0 0])))
        [book k] (marks n)
        height (apply max (map count pages))
        following (loop [b book, i k]
                    (let [b (mod (inc b) 3)
                          i (if (zero? b) (mod (inc i) height) i)]
                      (if (< i (count (pages b))) [b i] (recur b i))))]
    [(assoc game :bookmarks (assoc marks n following)) book k]))

(defn swaps?
  "A reader can change its slow state and pass the turn even when the words stay."
  [order]
  (and (:changed order) (not (:fixed order))))

(defn take-order [game n seat pages hits distance rule & [hold]]
  (let [{:keys [beat cursor]} (:clock game)
        [game book k] (if (= :walk rule)
                        (walk game n pages)
                        [game (hits (mod cursor (count hits))) distance])
        row (pages book)
        j (mod (inc k) (count row))
        [a b] [(row k) (row j)]
        old (get-in game [:clock :players seat :slow])
        now (if (= a b) old (sign (text/precedes? a b)))
        changed (not= old now)
        passed (and changed (#{:turn :walk} rule))
        fixed (when changed (held hold book [k j]))
        order (cond-> {:beat beat :seat seat :book book :place k :words [a b] :old old :new now
                       :changed changed :passed (boolean passed)}
                fixed (assoc :fixed fixed))]
    [(cond-> (assoc-in game [:clock :players seat :slow] now)
       (swaps? order) (update-in [:books book n] #(text/render text/words % (swap-neighbors row k)))
       passed  (assoc-in [:next n 1] seat))
     order]))
