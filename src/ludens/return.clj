(ns ludens.return
  "A one-use catch on the plug into Four. The paper and the linkage are optional."
  (:require [clojure.set :as set]
            [ludens.order :as o]))

;; Terms supplied after studying the two controls. Neither row names the caller.
(def pencil-card {"Take my hand." 3 "Hold my place." 0})
(def undertaking [:if :four-returns-my-stroke :seventh 3])

(defn fit [x kit]
  (when-not (and (= 6 (count (:minutes x)) (count (get-in x [:desk :votes])))
                 (:briefed x) (nil? (:pending x)) (nil? (:kit x))
                 (map? kit) (seq kit)
                 (every? #{:pencil :carbon :string} (keys kit))
                 (every? boolean? (vals (select-keys kit [:pencil :carbon])))
                 (or (not (contains? kit :string)) (#{:short :working :loose} (:string kit))))
    (throw (ex-info "Fit the instruments after the briefing, before the seventh." {:kit kit})))
  (cond-> (-> x (assoc :kit kit) (o/bench [:fit kit]))
    (or (:carbon kit) (:string kit)) (assoc :catch :waiting)
    (:carbon kit) (o/tell 3 [:signed undertaking])
    (:pencil kit) (o/tell 4 [:pencil-card pencil-card])
    (:pencil kit) (o/tell 3 [:pencil-card pencil-card])))

(defn cut [x part]
  (when-not (get-in x [:kit part])
    (throw (ex-info "That part isn't fitted." {:part part})))
  (-> x (update :kit dissoc part) (o/bench [:cut part])))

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
   check the conditional against the card actually supplied before delivery."
  [mail]
  (:left
   (reduce (fn [{:keys [card signed] :as reading} [kind slip]]
             (case kind
               :pencil-card (assoc reading :card slip)
               :signed (assoc reading :signed slip)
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
      (-> (assoc :pin nil) (o/bench [:pulled 1])))))

(defn close [x]
  (let [{:keys [pending pin kit]} x
        armed? (= :armed (:catch x))
        returning? (and armed? (get-in x [:desk :crossed 4]) (return-stroke? pending))]
    ;; The short line runs out of travel before contact. No carbon yet.
    (if (and returning? (= :short (:string kit)) (= pin 1))
      (o/bench x [:bound 4])
      (let [y (o/close x)]
        (cond
          (:pending y) y
          (and (= :waiting (:catch x)) (= 3 (:at pending)) (:output-turned pending)
               (get-in y [:desk :crossed 4]))
          (-> y (assoc :catch :armed) (o/bench [:armed 4]))
          (and (#{:waiting :armed} (:catch x)) (= 4 (:at pending))) (expire y returning?)
          :else y)))))
