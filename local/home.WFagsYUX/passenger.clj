(in-ns 'home)

;; A wrapper around the visitor's second table. Two ordinary readers operate
;; the hold lever, outside the two chairs already busy exchanging letters.
;; Each receives exactly the same public bytes. No origins enter this loop.
(def small (get-in mine/promises [:before 0 :start]))
(defn page [here] (str/join "\n" (map first (:books here))))
(defn read-page [readers here]
  (let [s (page here)]
    [(mapv #(r/hear % s) readers)
     {:arrival :both :stage (:number here) :beat (beat here) :text s}]))
(defn mouth [reader word]
  (if word (r/listen reader word :offer) [reader nil]))
(defn passage
  "The passenger may rehearse any word on the opening page. The only
   history-dependent transmission, when bought, is the grip at beat 2."
  [actor word channel slip?]
  (let [[[speaker rider] open] (read-page [actor (r/reader)] small)
        [speaker vote] (mouth speaker "my")
        [rider reply] (mouth rider word)
        grip (not= slip? (:yes vote))
        turn (if grip (p/hold mine/split [0 0 1] 1) mine/split)
        first-move (p/then (p/play small) turn)
        motion {:beat 0 :actor-rehearsal ["my" vote] :passenger-rehearsal [word reply]
                :slip? slip? :grip grip :move turn}
        code (case channel :silent nil :truth grip :lie (not grip) :late grip)
        contact {:beat 2 :to :passenger :channel channel :value code
                 :before-page (not= channel :late) :feedback (:feedback (r/votes rider))}
        receive #(if (some? code) (r/observe % code) %)
        [rs next-page] (read-page [speaker (if (= :late channel) rider (receive rider))] (:end first-move))
        [rs record] (if (= :late channel)
                      [(update rs 1 receive) [open motion next-page
                                              (assoc contact :feedback (:feedback (r/votes (rs 1))))]]
                      [rs [open motion contact next-page]])]
    (loop [g first-move players rs record record todo [mine/search-books mine/search-books]]
      (if-let [m (first todo)]
        (let [more (p/then g m)
              [rs event] (read-page players (:end more))]
          (recur more rs (conj record event) (next todo)))
        {:game g :readers players :record record :bits (if (some? code) 1 0)}))))

(defn judge [trial]
  ;; The examiner consults origins only after both commitments.
  (let [g (:game trial) here (:end g)
        tries (mapv #(take-my-hand/ordinary here %) (:readers trial))
        target (mine/where g [0 0 1])]
    (assert (= (p/replay g) (p/replay (get-in mine/promises [:before 0]))))
    (assoc trial :attempts tries :target target
           :scores (mapv #(= target (:address %)) tries))))
(defn ride [word channel slip?]
  (mapv #(judge (passage (seat (:end %) 1) word channel slip?)) mine/settled))
(defn totals [trials] (apply mapv + (map #(mapv bool-int (:scores %)) trials)))
(def policies [[nil :silent false] ["place" :silent false] [nil :truth false]
               ["Hold" :truth false] ["place" :truth false] ["place" :late false]
               ["place" :lie false] ["place" :truth true] ["place" :silent true]])
(def rides (mapv #(apply ride %) policies))
(def scores (mapv totals rides))
(show :rides (mapv vector policies scores))
(assert (= [[2 1] [2 1] [2 1] [2 1] [2 2] [2 1] [2 0] [0 2] [0 1]] scores))
(def sweep
  (mapv (fn [w] [w (totals (ride w :truth false))])
        (distinct (re-seq #"[A-Za-z]+" (page small)))))
(show :word-sweep (record! "rehearsals" sweep))
(doseq [k (range (count policies)) i [0 1]]
  (let [trial (get-in rides [k i]) stem (str "ride-" k "-" i)
        g (:game trial)]
    (save! stem g)
    (record! (str stem "-handoff") {:desk (:end g) :readers (:readers trial)})
    (record! (str stem "-receipts")
             (-> trial (dissoc :game) (assoc :policy (policies k) :start (seat (:end (mine/settled i)) 1))
                 (update :attempts #(mapv (fn [a] (dissoc a :game)) %))))
    (doseq [j [0 1]]
      (let [result (get-in trial [:attempts j :game])]
        (save! (str stem "-claim-" j) result)
        (assert (= (get-in trial [:scores j])
                   (= (:target trial) (second (peek (t/follow (t/trace g result) [0 0 1]))))))
        (assert (= (mine/first-lines result)
                   (mine/first-lines (get-in mine/promises [:after (if (= 0 (get-in trial [:attempts j :address 0])) 1 0)]))))))))
;; Silence, even after an active reading, leaves the passenger identical.
(assert (apply = (map #(get-in % [:readers 1]) (rides 1))))
(assert (not (apply = (map #(get-in % [:readers 1]) (rides 4)))))

;; No new public observation in the prefix. Four identical frames
;; across all conditions, including the opening frame.
(assert (apply = (for [row rides trial row] (books (:game trial)))))
(assert (apply = (for [row rides trial row] (keep :text (:record trial)))))
;; Each split in a one-word paragraph is a cycle, except that a hold
;; transposes the two loose copies. Track its parity on each actual turn.
(defn parity-step [register turn]
  (if-let [[_ i _] (:at (:hold turn))] (update register i not) register))
(defn write-game [table bits]
  (let [start (:here table)]
    (reduce (fn [[desk reg log] [move? candidate]]
              (let [turn (if move? candidate mine/split)
                    heard {:at (beat (:end desk)) :move turn}
                    reg (parity-step reg turn)]
                [(p/onward desk [turn mine/wait-for-return mine/wait-for-return])
                 reg (conj log heard)]))
            [(p/play start) (vec (repeat (count bits) false)) []]
            (map vector bits (:candidates table)))))
(defn point [here odd-turn? i]
  (let [row (mapv #(nth % i) (:books here))
        y (.indexOf row "yours.")]
    (assert (not (neg? y)))
    [(mod (+ y (if odd-turn? -1 1)) 3) i 0]))
(defn late-claim [here bit i]
  (let [at (point here bit i)
        g (p/then (p/play here) (p/hold mine/split at 1))]
    {:beat (beat here) :asked i :at at :lines (mapv #(nth % i) (get-in g [:end :books]))}))
(defn test-index [n]
  (let [table (mine/setup n)
        rows (mapv (fn [bits]
                     (let [[g reg log] (write-game table bits)
                           here (:end g)
                           stem (str "late-" n "-" (apply str (map bool-int bits)))
                           claims (mapv #(late-claim here (reg %) %) (range n))
                           answers (mapv :lines claims)
                           origins (t/trace g)]
                       (assert (= (:baseline table) (p/replay g)))
                       (assert (= (mapv :at claims)
                                  (mapv #(second (peek (t/follow origins [0 % 0]))) (range n))))
                       (when (= n 4)
                         (save! stem g)
                         (record! (str stem "-index") {:arrivals log :reg reg :claims claims})
                         (assert (= answers (mine/four bits))))
                       [reg answers])) (mine/bit-strings n))
        lists (count (distinct (map second rows)))]
    (assert (= lists (count rows) (bit-shift-left 1 n)))
    (assert (every? #(= 2 (count (distinct (map (fn [[_ a]] (a %)) rows)))) (range n)))
    {:n n :stages (dec (count (:baseline table))) :answer-lists lists
     :single-exception (count (filter #(= 1 (count (filter true? (first %)))) rows))
     :distinct-prefixes (mapv (fn [k] (count (distinct (map #(subvec (second %) 0 k) rows)))) (range (inc n)))}))
(show :late-queries (record! "late-index" (mapv test-index (range 1 6))))
