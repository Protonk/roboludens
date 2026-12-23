(ns ludens.return
  "A one-use catch on the plug into Four. The paper and the linkage are optional."
  (:require [clojure.set :as set]
            [ludens.order :as o]))

;; Terms supplied after studying the two controls. Neither row names the caller.
(def pencil-card {"Take my hand." 3 "Hold my place." 0})
(def undertaking [:if :four-returns-my-stroke :seventh 3])

;; Optional. The string passes through one seat's hand on its way to the pin.
;; The hand feels it take up slack and feels it let go. Nothing is written.
;; The string takes up slack only on Four's return of Three's crossing.
(def tether [:if :string-tugs :seventh 3])

(defn- holders [{:keys [hand scissors]}]
  (if (some? hand) [hand] (sort scissors)))

(defn- notify-holders [x item]
  (reduce #(o/tell %1 %2 item) x (holders (:kit x))))

(defn- fits? [{:keys [string hand scissors] :as kit} n]
  (let [seat? #(and (nat-int? %) (< % n))]
    (and (map? kit) (seq kit)
         (every? #{:pencil :carbon :string :hand :shears :scissors :receipt} (keys kit))
         (every? boolean? (vals (select-keys kit [:pencil :carbon :shears :receipt])))
         (or (not (contains? kit :string)) (#{:short :working :loose} string))
         (or (not (contains? kit :hand)) (and string (seat? hand)))
         (or (not (contains? kit :shears)) (contains? kit :hand))
         (or (not (contains? kit :scissors))
             (and string (nil? hand) (set? scissors) (seq scissors) (every? seat? scissors)))
         (or (not (contains? kit :receipt)) scissors))))

(defn fit [x kit]
  (when-not (and (= 6 (count (:minutes x)) (count (get-in x [:desk :votes])))
                 (:briefed x) (nil? (:pending x)) (nil? (:kit x))
                 (fits? kit (count (get-in x [:desk :votes]))))
    (throw (ex-info "Fit the instruments after the briefing, before the seventh." {:kit kit})))
  (cond-> (-> x (assoc :kit kit) (o/bench [:fit kit]))
    (or (:carbon kit) (:string kit)) (assoc :catch :waiting)
    (:carbon kit) (o/tell 3 [:signed undertaking])
    (:pencil kit) (o/tell 4 [:pencil-card pencil-card])
    (:pencil kit) (o/tell 3 [:pencil-card pencil-card])
    (or (:hand kit) (:scissors kit)) (notify-holders [:tether tether])
    (:scissors kit) (notify-holders [:on-tug :squeeze])))

;; A taut string that loses its hold is felt as slack, whatever let it go.
(defn- release [x]
  (if (= :taut (:tension x))
    (-> x (dissoc :tension) (notify-holders [:slack]))
    x))

(defn cut [x part]
  (when-not (and (#{:pencil :carbon :string} part) (get-in x [:kit part]))
    (throw (ex-info "That part isn't fitted." {:part part})))
  (cond-> (-> x (update :kit dissoc part) (o/bench [:cut part]))
    (= part :string) release))

(defn lift
  "Outside repair of the pin, as in ludens.order. A held, taut string goes slack."
  [x]
  (release (o/act x :lift)))

;; Every squeeze launches a stroke. The clock supplies their order of arrival.
;; A spring draws the string clear of all the blades when tension is lost.
(defn contact [x seat]
  (when-not (contains? (:strokes x) seat)
    (throw (ex-info "That seat has no stroke on the way." {:seat seat})))
  (let [left (disj (:strokes x) seat)
        y (-> (if (seq left) (assoc x :strokes left) (dissoc x :strokes))
              (o/bench [:contact seat]))]
    (if (and (= :taut (:tension y)) (get-in y [:kit :string]))
      (cond-> (-> y (update :kit dissoc :string) (o/bench [:cut :string seat]) release)
        (get-in y [:kit :receipt]) (o/tell seat [:cut :string]))
      y)))

;; Opus's :shears act immediately on sustained tension. With :scissors every
;; holder squeezes on the tug, even if the line goes slack before contact.
(defn- tug [x lasting?]
  (let [{:keys [hand shears scissors]} (:kit x)]
    (if (or (and (nil? hand) (nil? scissors)) (= :taut (:tension x)))
      x
      (let [y (notify-holders x [:tug (second tether)])]
        (cond
          scissors (cond-> (-> y (notify-holders [:squeeze])
                               (assoc :strokes scissors :tension :taut))
                     (not lasting?) release)
          (not lasting?) y
          shears (-> y (update :kit dissoc :string) (o/bench [:cut :string hand])
                     (o/tell hand [:cut :string]))
          :else (assoc y :tension :taut))))))

;; Four may write on the back of Three's accepted letter. The return post
;; is by hand and costs a delivery even when the plugs go on to stick.
(defn pencil-reply [mail]
  (let [[[_ card] & later] (drop-while #(not= :pencil-card (first %)) mail)
        [[sender seat] judgment & hearing] (drop-while #(not= [:from 3] (take 2 %)) later)
        line (some (fn [[kind s]] (when (= :hear kind) s)) hearing)]
    (when (and (= [sender seat] [:from 3]) (= judgment [:judgment :accept])
               (get card line) (not-any? #(= :written (first %)) hearing))
      {:line line :seventh (card line)})))

(defn call [x]
  (let [y (o/call x)]
    (if-let [slip (and (get-in y [:kit :pencil]) (= 4 (get-in y [:pending :at]))
                       (pencil-reply (o/inbox y 4)))]
      (-> y (o/tell 4 [:written slip]) (o/bench [:by-hand 4 3 slip])
          (o/tell 3 [:pencil slip]))
      y)))

(defn possible-sevenths
  "Three's reading of his mail. Silence supplies no premise. Trust the stamps,
   check the conditional against the card actually supplied before delivery.
   A tug counts only under the tether term received beforehand."
  [mail]
  (:left
   (reduce (fn [{:keys [card signed held] :as reading} [kind slip]]
             (case kind
               :pencil-card (assoc reading :card slip)
               :signed (assoc reading :signed slip)
               :tether (assoc reading :held slip)
               :tug (if (and (= held tether) (= slip (second tether)))
                      (update reading :left set/intersection #{(peek tether)})
                      reading)
               :pencil (if (and (contains? card (:line slip))
                                (= (:seventh slip) (get card (:line slip))))
                         (update reading :left set/intersection #{(:seventh slip)})
                         reading)
               :countersigned (if (= signed slip undertaking)
                                (update reading :left disj 0)
                                reading)
               reading))
           {:left #{0 3}} mail)))

(defn return-stroke?
  "Read a completed receipt, or test what a latched proposal would require."
  [receipt]
  (and (= 4 (:at receipt)) (:input-turned receipt)))

(defn- expire [x returned?]
  (let [{:keys [carbon string]} (:kit x)]
    (cond-> (-> x (assoc :catch :spent) (o/bench [:expire 4 returned?]))
      (and returned? carbon) (o/tell 3 [:countersigned undertaking])
      (and returned? (= :working string) (= 1 (:pin x)))
      (-> (assoc :pin nil) (o/bench [:pulled 1]) (tug false)))))

(defn close [x]
  (let [{:keys [pending pin kit]} x
        armed? (= :armed (:catch x))
        returning? (and armed? (get-in x [:desk :crossed 4]) (return-stroke? pending))]
    ;; The short line runs out of travel before contact. No carbon yet.
    (if (and returning? (= :short (:string kit)) (= pin 1))
      (-> x (o/bench [:bound 4]) (tug true))
      (let [y (o/close x)]
        (cond
          (:pending y) y
          (and (= :waiting (:catch x)) (= 3 (:at pending)) (:output-turned pending)
               (get-in y [:desk :crossed 4]))
          (-> y (assoc :catch :armed) (o/bench [:armed 4]))
          (and (#{:waiting :armed} (:catch x)) (= 4 (:at pending))) (expire y returning?)
          :else y)))))
