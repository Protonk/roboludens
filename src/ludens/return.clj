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

(defn fit [x kit]
  (when-not (and (= 6 (count (:minutes x)) (count (get-in x [:desk :votes])))
                 (:briefed x) (nil? (:pending x)) (nil? (:kit x))
                 (map? kit) (seq kit)
                 (every? #{:pencil :carbon :string :hand :shears} (keys kit))
                 (every? boolean? (vals (select-keys kit [:pencil :carbon :shears])))
                 (or (not (contains? kit :string)) (#{:short :working :loose} (:string kit)))
                 (or (not (contains? kit :hand))
                     (and (:string kit) (nat-int? (:hand kit))
                          (< (:hand kit) (count (get-in x [:desk :votes])))))
                 (or (not (contains? kit :shears)) (contains? kit :hand)))
    (throw (ex-info "Fit the instruments after the briefing, before the seventh." {:kit kit})))
  (cond-> (-> x (assoc :kit kit) (o/bench [:fit kit]))
    (or (:carbon kit) (:string kit)) (assoc :catch :waiting)
    (:carbon kit) (o/tell 3 [:signed undertaking])
    (:pencil kit) (o/tell 4 [:pencil-card pencil-card])
    (:pencil kit) (o/tell 3 [:pencil-card pencil-card])
    (contains? kit :hand) (o/tell (:hand kit) [:tether tether])))

;; A taut string that loses its hold is felt as slack, whatever let it go.
(defn- release [x]
  (if (= :taut (:tension x))
    (-> x (dissoc :tension) (o/tell (get-in x [:kit :hand]) [:slack]))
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

;; The hand feels a tug once per tension. With shears it cuts at once.
;; Its own cut needs no further notice. The answer stays in the latch.
(defn- tug [x lasting?]
  (let [{:keys [hand shears]} (:kit x)]
    (if (or (nil? hand) (= :taut (:tension x)))
      x
      (let [y (o/tell x hand [:tug (second tether)])]
        (cond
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
