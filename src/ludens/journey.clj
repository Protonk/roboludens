(ns ludens.journey
  (:require [clojure.string :as str]
            [ludens.clock :as clock]
            [ludens.letters :as letters]
            [ludens.position :as position]
            [ludens.reader :as reader]
            [ludens.text :as text]))

(def routes
  [{:route [:fr :de :en :fr :en] :early false}
   {:route [:fr :en :de :fr :en] :early false}
   {:route [:fr :de :en :fr :en] :early true}])

(defn identity-translation [departure _from _to] departure)

(defn- touch [a b]
  (let [[left x] (text/split-end a 3)
        [right y] (text/split-end b 3)]
    (if (and (= 3 (text/length x) (text/length y))
             (= (text/tail x 2) (text/tail y 2)))
      [(str left y) (str right x)]
      [a b])))

(defn- mark [clock action seat place word]
  (merge (select-keys (:parcel clock) [:number :letters])
         {:beat (:beat clock) :action action :seat seat :place place :word word}))

(defn- choose [sites clock]
  (sites (mod (:cursor clock) (count sites))))

(defn- leave [clock page seat early]
  (let [words (text/cut text/letters page)
        sites (letters/sites words 5)
        clock (assoc (clock/advance clock nil 1) :travelling true)]
    (if (or (empty? sites) (< (count (letters/sites words 3)) 2))
      [(assoc (clock/advance clock nil 2) :parcel nil) page []]
      (let [previous (:parcel clock)
            i (if previous (:place previous) (choose sites clock))
            pair (or previous (letters/pair (inc (:issued clock)) (words i) seat i))
            seat (:giver pair)
            other (- 1 seat)
            clock (assoc clock :parcel pair :issued (:number pair))
            players (:players clock)
            [a proposal] (reader/listen (players seat) (text/tail (words i) 3) :offer)
            give (assoc (mark clock :give seat i (words i)) :signal proposal)
            [words loose] (letters/give words pair)
            j (letters/partner words i seat)

            clock (clock/advance clock nil 1)
            b (reader/observe (players other) (:yes proposal))
            before [(words i) (words j)]
            wait? (and (:yes proposal) (not early))
            [x y :as after] (if wait? (apply touch before) before)
            [words held] (letters/take-at (assoc words i x j y) loose j)
            [b reply] (reader/listen b (text/tail (words j) 3) :reply)
            taken (assoc (mark clock :receive other j (words j))
                         :pair before :waited wait? :exchanged (not= before after) :signal reply)
            a (-> a (reader/learn (reader/features a) (reader/sign (:yes reply)))
                  (reader/observe (:yes reply)))
            clock (-> clock (clock/advance nil 1)
                      (assoc :players (assoc players seat a other b)))
            events (cond-> [give taken]
                     (:yes reply) (conj (mark clock :give other j (words j))))
            [words parcel] (if (:yes reply) (letters/give words held) [words nil])]
        [(assoc clock :parcel parcel) (text/render text/letters page words) events]))))

(defn- arrive [clock translated]
  (let [clock (assoc (clock/advance clock nil 1) :travelling false)]
    (if-let [parcel (:parcel clock)]
      (let [words (text/cut text/letters translated)
            sites (letters/sites words 3)]
        (when (empty? sites)
          (throw (ex-info "No receiving word for the pair in transit." {:parcel parcel})))
        (let [i (choose sites clock)
              [words delivered] (letters/take-at words parcel i)]
          [(assoc clock :parcel delivered)
           (text/render text/letters translated words)
           [(mark clock :receive (:giver delivered) i (words i))]]))
      [clock translated []])))

(defn- paragraph [clock page n {:keys [route early]} translate]
  (loop [clock (assoc clock :parcel nil), words page, steps []
         [[src dst] & more] (partition 2 1 route)]
    (if src
      (let [[hand departure sent] (leave clock words (mod n 2) early)
            translated (translate departure src dst)]
        (when-not (and (string? translated) (= 1 (count (text/paragraphs translated))))
          (throw (ex-info "Expected one translated paragraph." {:paragraph n :src src :dst dst})))
        (let [[clock arrival received] (arrive hand translated)
              record {:src src :dst dst :departure departure :hand hand :translated translated
                      :arrival arrival :events (into sent received)}]
          (recur clock arrival (conj steps record) more)))
      {:source page :steps steps :position clock})))

(defn journey
  "Translate takes one actual departure and its two language names."
  [french {:keys [route early] :as path} translate]
  (let [pages (text/paragraphs french)]
    (when-not (and (seq pages) (vector? route) (boolean? early)
                   (= :fr (first route)) (= :en (peek route))
                   (every? #{:fr :de :en} route))
      (throw (ex-info "Use French, German and English, starting in French and ending in English." path)))
    (loop [clock (clock/start [(reader/reader) (reader/reader)]), log []]
      (let [n (count log)]
        (if (= n (count pages))
          {:route route :early early :log log}
          (let [p (paragraph clock (pages n) n path translate)]
            (recur (:position p) (conj log p))))))))

(defn replay [{:keys [route early log] :as record}]
  (let [source (str/join "\n\n" (map :source log))
        saved (volatile! (mapcat :steps log))
        translate (fn [departure src dst]
                    (let [leg (first @saved)]
                      (when-not (= [departure src dst] ((juxt :departure :src :dst) leg))
                        (throw (ex-info "Different departure. Supply a new translation."
                                        {:src src :dst dst})))
                      (vswap! saved next)
                      (:translated leg)))]
    (when-not (= record (journey source {:route route :early early} translate))
      (throw (ex-info "The handovers disagree." {:route route})))
    (str/join "\n\n" (map #(-> % :steps peek :arrival) log))))

(defn entrance [records]
  (let [sources (mapv #(mapv :source (:log %)) records)]
    (when-not (and (= 3 (count sources)) (apply = sources))
      (throw (ex-info "Give three journeys of the same French manuscript." {})))
    (position/position (str/join "\n\n" (first sources)) (mapv replay records))))

(defn seatings
  "Same three books, same new clock. Within each row the pairs sit in journey order."
  [records]
  (let [table (entrance records)
        pairs (mapv #(-> % :log peek :position :players) records)
        seat (fn [players]
               (-> table
                   (assoc-in [:clock :players] players)
                   position/with-prior-fits
                   position/check))]
    {:whole       (mapv seat pairs)
     :without-fit (mapv #(seat (mapv reader/without-fit %)) pairs)
     :fresh       [table table table]}))
