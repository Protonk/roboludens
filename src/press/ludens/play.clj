(ns ludens.play
  (:require [ludens.exchange :as exchange]
            [ludens.game :refer [players-before step]]
            [ludens.journey :as journey]
            [ludens.position :as position]
            [ludens.reader :as reader]
            [ludens.text :as text]))

(defn substitute
  "Change one French word just before the move visits its paragraph. Both indices start at zero."
  [move paragraph place word]
  (assoc move :substitute [paragraph place word]))

(defn hold
  "Keep this many copies in place from [book paragraph word] for one move.
  The readers still hear, learn and pass the turn. Indices start at zero."
  [move at width]
  (assoc move :hold {:at at :width width}))

(defn- append-move [{:keys [end log] :as game} move]
  (let [move (cond-> move (sequential? (:witnesses move)) (update :witnesses vec))
        [there events] (step end move)]
    (assoc game :log (conj log {:supplies move :events events}) :end there)))

(defn play
  ([start] {:start (position/check start) :log [] :end start})
  ([start moves] (reduce append-move (play start) moves)))

(defn intervene
  "Begin a new record at a position. Supply [[path value] ...] together, before the next move."
  [before changes]
  (position/check before)
  (when-not (and (vector? changes) (seq changes)
                 (every? #(and (vector? %) (= 2 (count %))
                               (vector? (first %)) (seq (first %))) changes))
    (throw (ex-info "Give a vector of paths and replacement values." {})))
  (let [revise (fn [here [path value]]
                 (cond
                   ;; The first or last practiced reader can bring or take this ledger.
                   (= [:kept] path) (if (nil? value) (dissoc here :kept) (assoc here :kept value))
                   (contains? (get-in here (pop path)) (peek path)) (assoc-in here path value)
                   :else (throw (ex-info "Choose an existing place in the position." {:path path}))))]
    (assoc (play (reduce revise before changes))
           :intervention {:before before :changes changes
                          :stage (:number before) :beat (get-in before [:clock :beat])})))

(defn sit-in
  "Take a seat with your own memory. The outgoing reader must have settled its fitted loans."
  [here seat guest]
  (when-not (and (#{0 1} seat) (reader/reader? guest))
    (throw (ex-info "Choose a seat and a reader." {:seat seat})))
  (when (position/unsettled? here seat)
    (throw (ex-info "This reader still has a receipt to settle." {:seat seat})))
  (let [kept (if (= (:readout guest) (reader/empty-fit guest))
               (not-empty (dissoc (:kept here) seat))
               (assoc (:kept here) seat (:readout guest)))]
    (intervene here (cond-> [[[:clock :players seat] guest]]
                      (not= kept (:kept here)) (conj [[:kept] kept])))))

(defn from-journeys
  "Keep the three crossings with the game, outside the players' position."
  [records moves]
  (let [records (vec records)]
    (assoc (play (journey/entrance records) moves) :journeys records)))

(defn- replay-record
  [{:keys [start log end journeys intervention] :as game}]
  (when (contains? game :intervention)
    (let [revised (intervene (:before intervention) (:changes intervention))]
      (when-not (and (= start (:start revised)) (= intervention (:intervention revised)))
        (throw (ex-info "The intervention disagrees with the starting position." {})))))
  (when (and (contains? game :journeys)
             (not= start (journey/entrance journeys)))
    (throw (ex-info "The journeys lead to a different table." {})))
  (when-not (vector? log)
    (throw (ex-info "Missing stage log." {})))
  (let [positions
        (reduce (fn [positions {:keys [supplies events]}]
                  (let [here (peek positions)
                        [there actual] (step here supplies)]
                    (when-not (= actual events)
                      (throw (ex-info "The events disagree." {:stage (:number here)})))
                    (conj positions there)))
                [(position/check start)] log)]
    (when-not (= end (peek positions))
      (throw (ex-info "The exit disagrees with the replay." {})))
    positions))

(defn replay
  "Check every receipt and the exit. With shelves, also verify the attached consultations."
  ([game] (replay-record game))
  ([game shelves]
   (when-not (:journeys game)
     (throw (ex-info "This game has no attached journeys." {})))
   (doseq [record (:journeys game)] (journey/verify record shelves))
   (replay-record game)))

(defn onward
  "Check the existing game once, then play a continuation."
  [game moves]
  (replay game)
  (reduce append-move game moves))

(defn then
  "Check the record and play one more move."
  [game move]
  (onward game [move]))

(defn at [positions stage]
  (let [i (- stage (:number (first positions)))]
    (or (get positions i)
        (throw (ex-info "Choose a stage in this game." {:stage stage})))))

(defn through
  "Keep the record up to an absolute stage, including the journeys and earlier exchanges."
  [game stage]
  (let [here (at (replay game) stage)]
    (assoc game :end here :log (subvec (:log game) 0 (- stage (get-in game [:start :number]))))))

(defn variants
  "Replace the move leaving an absolute stage. Play the same continuation in each game."
  ([game stage choices]
   (replay game)
   (let [games (variants (:start game) (mapv :supplies (:log game)) stage choices)
         earlier (select-keys game [:journeys :intervention])]
     (mapv #(merge % earlier) games)))
  ([start plan stage choices]
   (let [moves (vec plan)
         i (- stage (:number start))]
     (when-not (and (nat-int? i) (< i (count moves)) (<= 2 (count choices)))
       (throw (ex-info "Choose an existing move and at least two alternatives." {:stage stage})))
     (let [prefix (play start (subvec moves 0 i))
           tail (subvec moves (inc i))]
       (mapv #(reduce append-move (append-move prefix %) tail) choices)))))

(defn- check-openings [openings]
  (let [changes (mapv :alter-echo openings)
        n (ffirst (first changes))]
    (when-not (and (= 3 (count openings)) (nat-int? n)
                   (= changes [[[n :reply-first]] nil [[n :reply-last]]])
                   (apply = (map #(dissoc % :alter-echo) openings))
                   (= :split (:phase (second openings))) (:echo (second openings)))
      (throw (ex-info "Move one reply first and last around an ordinary hearing." {})))
    n))

(defn trial [start openings tail]
  (check-openings openings)
  (mapv #(play start (cons % tail)) openings))

(defn pages [histories stage]
  (mapv #(position/manuscripts (at % stage)) histories))

(defn at-dates [positions book stages]
  (mapv #(nth (position/manuscripts (at positions %)) book) stages))

(defn- exchange [{:keys [move order]}]
  (cond
    move (let [turns (for [{:keys [book reversed distinct]} (:carried move)
                           :when (and reversed distinct)] book)]
           [:rotate (:starts move) (:width move) (:direction move) (set turns) (:fixed move)])
    (exchange/swaps? order) [:swap (:book order) (:place order)]))

(defn- separations [histories dates project]
  (let [same? (fn [stage] (apply = (map #(project (at % stage)) histories)))]
    (loop [dates dates, spans []]
      (if-let [apart (seq (drop-while same? dates))]
        (let [together (drop-while (complement same?) apart)]
          (recur together (conj spans [(first apart) (first together)])))
        (not-empty spans)))))

(defn latency
  "Compare aligned games. Each span in :pages-apart or :positions-apart gives
  [first different stage, first equal stage]. Nil means unseen by the end.
  Visits have [stage left, paragraph] as in hearing and view."
  [games]
  (let [spans (mapv #(vector (get-in % [:start :number]) (count (:log %))
                             (count (get-in % [:start :source]))) games)]
    (when-not (and (<= 2 (count games)) (apply = spans))
      (throw (ex-info "Compare at least two games over the same stages and paragraphs." {})))
    (let [[start n size] (first spans)
          histories (mapv replay games)
          dates (range start (inc (+ start n)))
          positions (separations histories dates identity)
          pages (separations histories dates :books)
          visit (fn [f]
                  (first (for [i (range n) p (range size)
                               :when (not (apply = (map #(f (get-in % [:log i :events p])) games)))]
                           [(+ start i) p])))]
      {:through (+ start n)
       :positions-differ (ffirst positions) :positions-reunite (second (first positions))
       :pages-differ (ffirst pages) :pages-reunite (second (first pages))
       :positions-apart positions :pages-apart pages
       :events-differ (visit identity)
       :forecasts-differ (visit #(get-in % [:proposal :forecast]))
       :offers-differ (visit #(get-in % [:proposal :yes]))
       :replies-differ (visit #(get-in % [:reply :yes]))
       :exchanges-differ (visit exchange)})))

(defn- visit [game stage paragraph]
  (let [index (- stage (get-in game [:start :number]))
        event (get-in game [:log index :events paragraph])]
    (or event (throw (ex-info "Choose a recorded visit." {:stage stage :paragraph paragraph})))))

(defn- deliveries [{:keys [arrivals reply beat]}]
  (or arrivals (when reply [{:beat beat :reply (:yes reply)}])))

(defn hearing [game stage paragraph]
  "The tokens in arrival order. Use view for the answer the reader took from each."
  (mapv (fn [{:keys [letter token reply]}] (or letter token (if reply :yes :no)))
        (deliveries (visit game stage paragraph))))

(defn view
  "Inspect the move leaving stage, including any earlier visits in that move."
  [game stage paragraph]
  (let [{:keys [seat word action] :as event} (visit game stage paragraph)
        here (at (replay game) stage)
        move (get-in game [:log (- stage (get-in game [:start :number])) :supplies])
        players (players-before here move paragraph)]
    (merge {:action action :paragraph paragraph :readers (mapv reader/votes players)}
           (select-keys event [:substitution :forgotten :order :appointment :hold :move])
           (when (:order move)
             {:requested (:order move) :order-on (:order-on move :forget)})
           (when (= action :lend)
             (assoc (reader/view (players seat) (text/tail word 3) (deliveries event))
                    :seat seat :word word :reply (:reply event))))))

(defn comparison
  "Replay all three games, including attempts that delivered the same reply in the same place."
  [games]
  (let [plans (mapv #(mapv :supplies (:log %)) games)
        paragraph (check-openings (mapv first plans))
        stage (get-in (first games) [:start :number])]
    (when-not (and (apply = (map :start games)) (apply = (map rest plans)))
      (throw (ex-info "The starts or subsequent instructions differ." {})))
    (let [histories (mapv replay games)
          events (mapv #(get-in % [:log 0 :events paragraph]) games)]
      {:opening {:stage stage :paragraph paragraph
                 :requested [:reply-first :ordinary :reply-last]
                 :action (:action (first events))
                 :heard (mapv #(hearing % stage paragraph) games)
                 :distinct-orders (count (distinct (keep :arrivals events)))
                 :distinct-positions (count (distinct (map second histories)))}
       :histories histories})))

(defn controlled
  "Just the histories of a comparison. Use comparison to see which deliveries coincided."
  [games]
  (:histories (comparison games)))
