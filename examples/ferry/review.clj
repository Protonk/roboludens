(ns ferry)

;; Opus's exercise. The sender can buy trials before the exam. Only the
;; selected byte goes to the newborn. Nothing is fitted on an exam cue.
(defn- reckon [world rack journeys terms]
  (reduce (fn [r route]
            (let [t (f/sail world rack route terms)]
              (-> r
                  (update :journeys inc)
                  (update :home + (if (:home t) 1 0))
                  (update :bill + (:bill t))
                  (update :net + (:net t)))))
          {:journeys 0 :home 0 :bill 0 :net 0} journeys))

(defn choose
  "Post a blank or an installed part. Try (choose 16 (pilot :private 16)).
   Compare on the last 24 fitting pairs or all 576. One extra comparison
   costs 8. Everyone pays rent and postage for every trial, including ties."
  ([seat rack] (choose seat rack :trial nil))
  ([seat rack budget price]
   (let [fit (:fit (f/split seat))
         routes (case budget
                  :trial (mapv #(first (f/supplies fit :always (peek offers) %)) (range 24))
                  :all (vec (f/pairs fit)))
         trial (fn [code]
                 (assoc (reckon (original seat) rack routes
                                {:relief :lend :price price :send code}) :send code))
         trials (mapv trial (f/letters rack))
         best (reduce (fn [a b] (if (> (:net b) (:net a)) b a)) trials)
         fee (* 8 (dec (count trials)))]
     {:send (:send best) :changed (not= (:send best) (f/pack rack))
      :trials trials :fee fee :journeys (reduce + (map :journeys trials))
      :bill (+ fee (reduce + (map :bill trials)))})))

(defn- sit [racks letters price rule]
  (reduce (partial merge-with +) {}
          (for [seat (range (count racks))]
            (reckon (original seat) (racks seat) (f/pairs (:exam (f/split seat)))
                    {:relief :lend :send (get letters seat) :price price :first-call rule}))))

(defn- mailing [racks budget price]
  (let [choices (mapv #(choose % (racks %) budget price) (range (count racks)))
        letters (mapv :send choices)]
    {:letters letters :changed (count (filter :changed choices))
     :journeys (reduce + (map :journeys choices)) :bill (reduce + (map :bill choices))
     :cut (sit racks letters nil :ordinary) :joined (sit racks letters 2 :ordinary)}))

(defn review
  "Opus's rights and choice experiments, independently replayed. Use
   (review :private) for the first order or (review :lend 8448) for the next."
  ([s] (review s 0))
  ([s offset]
   (let [order (f/agenda (subs @clock/strip offset))
         racks (if (zero? offset) (get-in @first-run [:runs s :programs 192])
                   (get-in (train s order) [:programs 192]))]
     {:cut (sit racks nil nil :ordinary)
      :rights (into {} (for [rule [:ordinary :near-only :reserve :force]]
                         [rule (sit racks nil 2 rule)]))
      :choice (into {} (for [[budget price] [[:trial nil] [:all nil] [:all 2]]]
                         [[budget price] (mailing racks budget price)]))})))

(defn review-orders []
  (into (sorted-map)
        (for [offset offsets]
          [offset (into {} (for [s schools] [s (review s offset)]))])))

(defn verify-review []
  (= [:ferry-review (review-orders)]
     (save/read-record "examples/ferry/review.edn")))
