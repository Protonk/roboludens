(ns ludens.game
  (:require [ludens.clock :as clock]
            [ludens.exchange :as exchange]
            [ludens.letters :as letters]
            [ludens.position :as position]
            [ludens.reader :as reader]
            [ludens.text :as text]))

(defn- tick
  ([game] (tick game 1))
  ([game n] (update game :clock clock/advance (:tape game) n)))

(defn- lend [game n words seat i {:keys [carry echo changes skip-fit nyem hold]}]
  (let [number (inc (get-in game [:clock :issued]))
        word (words i)
        pair (letters/pair number word seat i)
        players (get-in game [:clock :players])
        before (when carry (mapv :slow players))
        [giver offer] (reader/listen (players seat) (text/tail word 3) :offer)
        brief? (and (or (= :all nyem) (contains? nyem n))
                    (not (zero? (:forecast offer))))
        x (when-not (contains? skip-fit n) (reader/features giver))
        [words loose] (letters/give words pair)
        j (letters/partner words i seat)

        game (tick game)
        [words held] (letters/take-at words loose j)
        other (- 1 seat)
        receiver (reader/observe (players other) (:yes offer))
        [receiver reply] (reader/listen receiver (text/tail (words j) 3) :reply)
        ;; The reply moves the books. The giver learns and forgets what it heard.
        heard (if brief? (assoc reply :token :nyem :yes (pos? (:forecast offer))) reply)
        y (reader/sign (:yes heard))
        timing (if echo (get changes n :ordinary) :mute)
        arrivals (reader/arrivals (get-in game [:clock :beat]) (:letters pair) offer heard timing)
        giver (-> (cond-> giver x (reader/learn x y))
                  (reader/receive arrivals))
        loan {:pair held :origin i :features x :reply y :exposed 0}
        game (-> game
                 (assoc-in [:clock :issued] number)
                 (assoc-in [:clock :players] (assoc players seat giver other receiver))
                 (assoc-in [:loans n] loan)
                 (assoc-in [:next n] nil)
                 (update-in [:french n] #(text/render text/letters % words)))
        [game move] (exchange/rotate game n i offer reply before hold)]
    [game (cond-> {:action :lend :seat seat :word word :received (words j)
                   :loan loan :proposal offer :reply reply :move move}
            (or brief? (not= :mute timing)) (assoc :arrivals arrivals))]))

(defn- split [game n move]
  (let [game (tick game)
        [place player] (get-in game [:next n])
        seat (or player (mod n 2))
        follow? (and place (not (contains? (:skip-appointment move) n)))
        words (text/cut text/letters (get-in game [:french n]))
        sites (letters/sites words 5)]
    (cond
      (get-in game [:loans n])
      [(tick game) {:action :outstanding :seat seat}]

      (or (< (count (letters/sites words 3)) 2) (and (empty? sites) (not follow?)))
      [(tick game) {:action :no-site :seat seat}]

      :else
      (let [i (if follow? place (sites (mod (get-in game [:clock :cursor]) (count sites))))]
        (lend game n words seat i move)))))

(defn- question [game n i target]
  (let [source (text/cut text/letters (get-in game [:source n]))]
    (if target
      (let [row (filterv #(>= (text/length %) 2) (text/cut text/letters (target n)))]
        (when (seq row)
          (text/tail (row (quot (* i (count row)) (count source))) 2)))
      (text/tail (source i) 2))))

(defn- search [pages witnesses ending]
  (let [distance (reduce max 0 (map #(count (pages %)) witnesses))]
    (loop [k 0]
      (if (= k distance)
        [k []]
        (let [hits (filterv (fn [b]
                              (when-let [word (get (pages b) k)]
                                (= (text/tail word 2) ending)))
                            witnesses)]
          (if (seq hits) [k hits] (recur (inc k))))))))

(defn- repay [game n loan pages hits k {:keys [order order-on forget hold]} event]
  (let [{:keys [pair features reply]} loan
        [restored home word] (letters/restore (get-in game [:french n]) loan)
        seat (:giver home)
        forgotten (and forget (some? features))
        game (cond-> (-> game
                         (assoc-in [:french n] restored)
                         (assoc-in [:next n] [(:place pair) (:giver pair)])
                         (assoc-in [:loans n] nil))
               forgotten (update-in [:clock :players seat] reader/forget features reply)
               (and features (not forget))
               (update-in [:kept seat] reader/add-receipt features reply))
        [game taken] (if (and order (or forgotten (= :return order-on))
                              (or (= order :walk) (seq hits)))
                       (exchange/take-order game n seat pages hits k order hold)
                       [game nil])]
    [game (cond-> (assoc event :action :return :pair home :forgotten forgotten
                         :appointment (get-in game [:next n]) :word word)
            taken (assoc :order taken))]))

(defn- gang [game n {:keys [target witnesses] :as move}]
  (if-let [{:keys [pair origin exposed] :as loan} (get-in game [:loans n])]
    (let [ending (question game n origin target)
          pages (exchange/rows game n)
          [k hits] (search pages witnesses ending)
          game (tick game (inc k))
          letter (when (empty? hits) (nth (text/characters (:letters pair)) exposed))
          event {:number (:number pair) :question ending :hits hits :exposed letter}]
      (if (and letter (zero? exposed))
        [(assoc-in game [:loans n :exposed] 1) (assoc event :action :wait)]
        (repay game n loan pages hits k move event)))
    [game {:action :clear}]))

(defn- change-word [game n place word]
  (when (get-in game [:loans n])
    (throw (ex-info "Wait for this paragraph's loan to return." {:paragraph n})))
  (let [page (get-in game [:source n])
        words (text/cut text/letters page)]
    (when-not (and (nat-int? place) (get words place)
                   (string? word) (re-matches text/letters word))
      (throw (ex-info "Choose an existing place and one French word."
                      {:paragraph n :place place :word word})))
    (let [revised (text/render text/letters page (assoc words place word))]
      [(-> game (assoc-in [:source n] revised) (assoc-in [:french n] revised) position/check)
       {:place place :from (words place) :to word}])))

(defn- check-hold [books hold]
  (let [at (:at hold), width (:width hold)]
    (when-not (and (map? hold) (= #{:at :width} (set (keys hold)))
                   (vector? at) (= 3 (count at)) (every? nat-int? at) (pos-int? width)
                   (let [[b n k] at]
                     (and (< b (count books)) (< n (count (books b)))
                          (<= k (- (count (text/cut text/words (get-in books [b n]))) width)))))
      (throw (ex-info "Choose a span of words in one book and paragraph." {:hold hold})))))

(defn- prepare [books {:keys [phase echo alter-echo skip-fit skip-appointment nyem order order-on
                              witnesses target substitute] :as move}]
  (let [size (count (first books))
        allowed (case phase
                  :split #{:phase :echo :carry :alter-echo :skip-fit :skip-appointment :nyem}
                  :gang  #{:phase :order :order-on :forget :witnesses :target}
                  (throw (ex-info "Choose a split or a gang." {:phase phase})))
        changes (into {} alter-echo)
        target (when target (text/paragraphs target))]
    ;; Hit order breaks ties. Equal sets can visit the books in different orders.
    (when (and (contains? move :witnesses) (not (sequential? witnesses)))
      (throw (ex-info "Give the witnesses in order, for example [2 1 0]." {:move move})))
    (when (contains? move :hold) (check-hold books (:hold move)))
    (when-not (and (every? (conj allowed :substitute :hold) (keys move))
                   (or (not (contains? move :substitute))
                       (and (vector? substitute) (= 3 (count substitute))
                            (nat-int? (first substitute)) (< (first substitute) size)))
                   (every? boolean? (vals (select-keys move [:echo :carry :forget])))
                   (or (not (contains? move :nyem)) (= :all nyem)
                       (and (vector? nyem) (every? #(and (nat-int? %) (< % size)) nyem)))
                   (or (empty? changes) echo)
                   (= (count changes) (count alter-echo))
                   (every? #{:mute :reply-first :reply-last} (vals changes))
                   (every? #(and (nat-int? %) (< % size))
                           (concat skip-fit skip-appointment (keys changes)))
                   (or (nil? order) (#{:walk :turn :sign} order))
                   (or (not (contains? move :order-on)) (and order (#{:forget :return} order-on)))
                   (every? #{0 1 2} witnesses)
                   (or (nil? target) (= size (count target))))
      (throw (ex-info "Invalid instruction for this stage." {:move move})))
    (merge {:witnesses [0 1 2] :forget true} move
           {:changes changes :target target :skip-fit (set skip-fit)
            :nyem (if (= :all nyem) :all (set nyem))
            :skip-appointment (set skip-appointment)})))

(defn- visit-through [position move stop]
  (let [instruction (prepare (:books position) move)
        [paragraph place word] (:substitute instruction)
        held-paragraph (get-in instruction [:hold :at 1])
        ordinary (dissoc instruction :hold)
        visit (case (:phase move) :split split :gang gang)]
    (loop [game position, n 0, events []]
      (if (= n stop)
        [game events]
        (let [start (get-in game [:clock :beat])
              [game change] (if (= n paragraph) (change-word game n place word) [game nil])
              move (if (= n held-paragraph) instruction ordinary)
              [game event] (visit game n move)
              event (cond-> (assoc event :paragraph n :start start :beat (get-in game [:clock :beat]))
                      (:hold move) (assoc :hold (:hold move))
                      change (assoc :substitution change))]
          (recur game (inc n) (conj events event)))))))

(defn players-before [position move paragraph]
  (when-not (and (nat-int? paragraph) (< paragraph (count (:source position))))
    (throw (ex-info "Choose a paragraph in this game." {:paragraph paragraph})))
  (get-in (visit-through position move paragraph) [0 :clock :players]))

(defn step
  "One stage returns the new position and the events in their order of arrival."
  [position move]
  (let [[game events] (visit-through position move (count (:source position)))]
    [(update game :number inc) events]))
