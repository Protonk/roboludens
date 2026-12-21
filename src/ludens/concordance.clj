(ns ludens.concordance
  (:require [clojure.string :as str]
            [ludens.text :as text])
  (:import [java.text Normalizer Normalizer$Form]
           [java.util Locale]))

(defn words [s]
  (text/cut text/words (.toLowerCase (Normalizer/normalize s Normalizer$Form/NFC) Locale/ROOT)))

(defn cover
  "Remove a word by its zero-based place. Keep the words on each side."
  [s place]
  (let [row (words s)]
    (when-not (and (nat-int? place) (< place (count row)))
      (throw (ex-info "Choose a word in the passage." {:place place})))
    [(vec (take place row)) (vec (drop (inc place) row))]))

(defn reveal [[before after] left right]
  (when-not (and (nat-int? left) (nat-int? right) (<= left (count before))
                 (<= right (count after)) (pos? (+ left right)))
    (throw (ex-info "Choose visible words beside the gap." {:left left :right right})))
  [(vec (take-last left before)) (vec (take right after))])

(defn cue
  "Cover the word at place, or open a gap before it. Count words in the departure."
  [departure {:keys [place gap left right] :as question}]
  (let [row (words departure)]
    (when-not (and (nat-int? place) (<= place (count row))
                   (#{:word :between} gap))
      (throw (ex-info "Locate the gap in the departure." {:question question})))
    (reveal (if (= gap :word)
              (cover departure place)
              [(subvec row 0 place) (subvec row place)])
            left right)))

(defn- token? [s]
  (and (string? s) (re-matches text/words s)))

(defn- cue? [x]
  (and (vector? x) (= 2 (count x)) (every? vector? x)
       (some seq x) (every? token? (apply concat x))))

(defn- anchor [cue]
  (when-not (cue? cue)
    (throw (ex-info "Give at least one word beside the gap." {:cue cue})))
  (let [[left right] cue]
    (if (seq left)
      [(first left) (count left) cue]
      [(peek right) (- (count right)) cue])))

(defn- fits? [row i [left right]]
  (let [a (- i (count left)), b (+ i 1 (count right))]
    (and (<= 0 a) (<= b (count row))
         (= left (subvec row a i)) (= right (subvec row (inc i) b)))))

(defn- scan [index anchors book s]
  (loop [[part & more] (text/clauses s)
         offset 0, result index]
    (if-not part
      (assoc-in result [:sizes book] offset)
      (let [row (words part)
            hits (for [j (range (count row))
                       [_ delta cue] (anchors (row j))
                       :let [i (+ j delta)]
                       :when (fits? row i cue)]
                   [cue i])]
        (recur more (+ offset (count row))
               (reduce (fn [out [cue i]]
                         (let [context [(vec (take-last 8 (subvec row 0 i)))
                                        (vec (take 8 (subvec row (inc i))))]]
                           (update-in out [:matches cue (row i) context]
                                      (fnil conj []) [book (+ offset i)])))
                       result hits))))))

(defn index
  "Read [book-id text] pairs once. Group copies by up to eight words on each side.
  Locations are [book-id zero-based word offset]."
  [cues books]
  (let [cues (distinct cues)
        anchors (group-by first (map anchor cues))
        empty-index {:sizes {} :matches (into (sorted-map) (map #(vector % (sorted-map)) cues))}
        add (fn [out [id s]]
              (when (contains? (:sizes out) id)
                (throw (ex-info "Duplicate book." {:id id})))
              (scan out anchors id s))
        copies #(mapv vec (sort (vals %)))]
    (-> (reduce add empty-index books)
        (update :matches update-vals #(update-vals % copies)))))

(defn- status [answers]
  (cond (nil? answers) :unindexed
        (empty? answers) :silent
        (= 1 (count answers)) :single
        :else :several))

(defn ask [{:keys [matches sizes shelf editions]} cue]
  (when-not (and (map? matches) (cue? cue))
    (throw (ex-info "Give a shelf and a gap." {:cue cue})))
  (let [answers (get matches cue)]
    {:shelf (or shelf :local) :editions editions :sizes sizes
     :cue cue :status (status answers) :answers answers}))

(defn verify [shelves {:keys [shelf cue] :as hearing}]
  (when-not (= hearing (ask (get shelves shelf) cue))
    (throw (ex-info "The shelf gives a different hearing." {:shelf shelf :cue cue})))
  hearing)

(defn summary [{:keys [answers]}]
  (update-vals answers
               (fn [groups]
                 {:occurrences (reduce + (map count groups))
                  :passages (count groups)
                  :books (count (set (map first (mapcat identity groups))))})))

(defn- check [{:keys [shelf cue answers sizes editions] :as hearing}]
  (let [location? (fn [[book offset :as location]]
                    (and (vector? location) (= 2 (count location))
                         (nat-int? offset) (< offset (get sizes book 0))))
        group? #(and (vector? %) (seq %) (every? location? %))]
    (when-not (and shelf (cue? cue) (map? sizes) (every? nat-int? (vals sizes))
                   (or (nil? editions) (= (set (keys sizes)) (set (keys editions))))
                   (= (:status hearing) (status answers))
                   (or (nil? answers) (map? answers))
                   (every? token? (keys answers))
                   (every? #(and (vector? %) (seq %) (every? group? %)) (vals answers)))
      (throw (ex-info "Incomplete hearing." {:shelf shelf :cue cue})))))

(defn choose [{:keys [answers] :as hearing} rule]
  (check hearing)
  (cond
    (= :unique rule) (when (= 1 (count answers)) (ffirst answers))
    (= :withhold rule) nil
    (and (vector? rule) (= 2 (count rule)) (= :supply (first rule))
         (contains? answers (second rule))) (second rule)
    :else (throw (ex-info "Choose a rule or supply one of the answers." {:rule rule}))))

(defn delivery
  "The span selects how many words beside the gap to print, independently of the cue."
  [hearing {:keys [question rule span before after fallback]
            :or {rule :unique span [0 0] before "" after ""}}]
  (let [[left right] span
        [a b] (:cue hearing)
        word (choose hearing rule)]
    (when-not (and (vector? span) (= 2 (count span)) (every? nat-int? span)
                   (<= left (count a)) (<= right (count b))
                   (string? before) (string? after) (or word (string? fallback)))
      (throw (ex-info "Check the span, frame and fallback." {:span span})))
    {:question question :hearing hearing :rule rule :span span
     :before before :after after :fallback fallback
     :word word :phrase (when word (str/join " " (concat (take-last left a) [word] (take right b))))}))
