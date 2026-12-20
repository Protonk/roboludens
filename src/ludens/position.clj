(ns ludens.position
  (:require [clojure.string :as str]
            [ludens.clock :as clock]
            [ludens.letters :as letters]
            [ludens.reader :as reader]
            [ludens.text :as text]))

(defn- signs? [xs]
  (and (vector? xs) (= 10 (count xs)) (every? #{-1 1} xs) (= 1 (peek xs))))

(defn- line? [row]
  (and (vector? row) (= 10 (count row)) (every? integer? row)))

(defn- fit? [{:keys [adj det rhs] :as fit}]
  (and (integer? det) (pos? det) (line? rhs)
       (vector? adj) (= 10 (count adj)) (every? line? adj)
       (or (> det 1) (= fit reader/blank-fit))))

(defn- reader? [{:keys [fast slow readout]}]
  (and (nat-int? fast) (< fast 256) (#{-1 1} slow) (fit? readout)))

;; The pair now names its holder. The other seat fitted the reply.
(defn- receipts [loans]
  (for [{:keys [pair features reply]} loans :when features]
    [(- 1 (:giver pair)) features reply]))

(defn- check-fits [{:keys [clock loans kept number]}]
  (let [base (mapv #(get kept % reader/blank-fit) [0 1])
        expected (reduce (fn [fits [seat x y]]
                           (update fits seat reader/add-receipt x y))
                         base (receipts loans))]
    (doseq [seat [0 1]]
      (when-not (= (expected seat) (get-in clock [:players seat :readout]))
        (throw (ex-info "The reader's fit disagrees with the outstanding loans."
                        {:stage number :seat seat}))))))

(defn with-prior-fits
  "Separate previously learned material when seating readers or importing a version 1 position."
  [{:keys [clock loans] :as game}]
  (let [prior (reduce (fn [players [seat x y]] (update players seat reader/forget x y))
                      (:players clock) (receipts loans))
        kept (into {} (for [[seat player] (map-indexed vector prior)
                            :when (not= reader/blank-fit (:readout player))]
                        [seat (:readout player)]))]
    (cond-> game (seq kept) (assoc :kept kept))))

(defn- check-loan [source french issued {:keys [pair origin features reply exposed] :as loan}]
  (and (nat-int? origin) (not= origin (:place pair))
       (#{0 1} exposed) (#{-1 1} reply) (or (nil? features) (signs? features))
       (pos-int? (:number pair)) (<= (:number pair) issued)
       (#{0 1} (:giver pair)) (= 1 (:deliveries pair))
       (nat-int? (:place pair)) (re-matches #"\p{L}{2}" (:letters pair))
       (= source (first (letters/restore french loan)))))

(defn check [{:keys [source books french clock next number tape loans hand bookmarks kept] :as game}]
  (let [size (count source)
        {:keys [beat cursor issued players travelling parcel]} clock
        aligned? #(and (vector? %) (= size (count %)))
        numbers (keep #(get-in % [:pair :number]) loans)]
    (when-not (and (pos? size) (nat-int? number) (nil? hand)
                   (or (nil? tape) (and (string? tape) (re-matches #"[HT]+" tape)))
                   (every? nat-int? [beat cursor issued]) (false? travelling) (nil? parcel)
                   (vector? players) (= 2 (count players)) (every? reader? players)
                   (or (nil? kept) (and (map? kept) (every? #{0 1} (keys kept))
                                        (every? fit? (vals kept))))
                   (vector? books) (= 3 (count books))
                   (every? aligned? [source french loans next]) (every? aligned? books)
                   (every? #(and (string? %) (not (str/blank? %))) source)
                   (every? #(and (string? %) (re-find text/words %)) (mapcat identity books))
                   (or (nil? bookmarks) (aligned? bookmarks))
                   (= (count numbers) (count (set numbers))))
      (throw (ex-info "Invalid manuscript, reader or clock in position." {:stage number})))
    (doseq [i (range size)]
      (when-not
       (and (if-let [loan (loans i)]
              (and (nil? (next i)) (check-loan (source i) (french i) issued loan))
              (= (source i) (french i)))
            (or (nil? (next i))
                (let [[k seat :as appointment] (next i)
                      word (get (text/cut text/letters (source i)) k)]
                  (and (vector? appointment) (= 2 (count appointment)) (#{0 1} seat)
                       (nat-int? k) word (>= (text/length word) 3))))
            (or (nil? bookmarks)
                (let [[book k :as mark] (bookmarks i)]
                  (and (vector? mark) (= 2 (count mark)) (#{0 1 2} book) (nat-int? k)
                       (< k (count (text/cut text/words (get-in books [book i]))))))))
        (throw (ex-info "Lost loan, bookmark or appointment." {:stage number :paragraph i}))))
    (check-fits game)
    game))

(defn position
  ([french books] (position french books {}))
  ([french books options]
   (when (seq (remove #{:tape :players :next} (keys options)))
     (throw (ex-info "Only tape, players and appointments can be supplied." {})))
   (let [source (text/paragraphs french)
         empty-row (vec (repeat (count source) nil))]
     (-> {:number 0 :source source :french source :books (mapv text/paragraphs books)
          :tape (:tape options) :loans empty-row :next (:next options empty-row) :hand nil
          :clock (clock/start (:players options [(reader/reader) (reader/reader)]))}
         with-prior-fits
         check))))

(defn manuscripts [game]
  (mapv #(str/join "\n\n" %) (:books game)))
