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

(defn rotate-rows
  "Move entries by address. The same instructions can carry words or their origins."
  [rows {:keys [starts width direction carried]}]
  (let [turns (set (map :book (filter :reversed carried)))]
    (mapv (fn [to row]
            (let [from (mod (- to direction) 3)
                  i (starts from)
                  strip (subvec (rows from) i (+ i width))]
              (reduce-kv #(assoc %1 (+ (starts to) %2) %3)
                         row (if (turns from) (vec (rseq strip)) strip))))
          (range) rows)))

(defn swap-neighbors [row k]
  (let [j (mod (inc k) (count row))]
    (assoc row k (row j) j (row k))))

(defn rotate [game n i offer reply before]
  (let [cursor (get-in game [:clock :cursor])
        pages (rows game n)
        width (apply min (+ (:heard offer) (:heard reply)) (map count pages))
        direction (sign (:yes offer))
        starts (mapv (fn [page]
                       (let [last-place (- (count page) width)
                             offset (mod (+ cursor i) (inc last-place))]
                         (if (:yes reply) offset (- last-place offset))))
                     pages)
        move (cond-> {:starts starts :width width :direction direction}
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

(defn take-order [game n seat pages hits distance rule]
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
        passed (and changed (#{:turn :walk} rule))]
    [(cond-> (assoc-in game [:clock :players seat :slow] now)
       changed (update-in [:books book n] #(text/render text/words % (swap-neighbors row k)))
       passed  (assoc-in [:next n 1] seat))
     {:beat beat :seat seat :book book :place k :words [a b] :old old :new now
      :changed changed :passed (boolean passed)}]))
