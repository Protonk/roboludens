(ns agnesi
  "Run ./play agnesi. The third contact has just closed."
  (:require [clojure.repl :refer [doc source]]
            [ludens.agnesi :as w :refer [network play then replay through save! open-game]]))

(def triangle {:a [0 1] :b [1 2] :c [2 0]})

(defn deal
  "Choose A at +3 or -3. Supply the matching B unless explicitly overridden."
  ([a] (deal a {}))
  ([a {:keys [pulse bridge b] :or {pulse 25 bridge -4} :as opts}]
   (let [settings {:a a :b (or b (if (neg? bridge) a (- a))) :c bridge}
         rules (merge {:plastic #{:a :b} :once #{:c}} (dissoc opts :pulse :bridge :b))]
     (play (network [pulse 0 0] triangle settings rules)))))

(defn away [game] (then game :a :c :b))
(defn back [game] (then game :b :a))
(defn trip [game] (back (away game)))
(defn path [game] (mapv :wires (replay game)))
(defn home? [game] (= (get-in game [:start :wires]) (get-in game [:end :wires])))

(defn wind
  "Keep turning A C B, passing over spent contacts. Count completed contacts.
   The clerk keeps the phase so a saved hand can continue."
  [game n]
  (when-not (nat-int? n)
    (throw (ex-info "Count contacts with a nonnegative integer." {:n n})))
  (loop [g game left n]
    (let [order (case (:edge (peek (:log g)))
                  :a [:c :b :a] :c [:b :a :c] [:a :c :b])
          edge (some (set (w/available (:end g))) order)]
      (if (and (pos? left) edge)
        (recur (then g edge) (dec left))
        g))))

(defn show [game]
  (mapv (fn [edge {:keys [wires settings bit]}]
          [edge wires (mapv settings [:a :b :c]) bit])
        (cons :start (map :edge (:log game))) (replay game)))

(defn reachable
  "Close a small finite hand under all remaining moves. Never report a partial set."
  [here]
  (when (= :ideal (:rule here))
    (throw (ex-info "The rational orbit need not be finite." {})))
  (loop [pending [here] seen #{}]
    (if-let [p (peek pending)]
      (cond
        (seen p) (recur (pop pending) seen)
        (= 10000 (count seen)) (throw (ex-info "Stopped before closure." {:size (count seen)}))
        :else (recur (into (pop pending) (map #(first (w/step p %)) (w/available p)))
                     (conj seen p)))
      seen)))

(defn census
  "At the turn, let the player try any word in A and B, including the empty one."
  ([] (census 3 25))
  ([a pulse]
   (mapv (fn [plastic]
           (let [turn (away (deal a {:pulse pulse :plastic plastic}))
                 states (reachable (:end turn))]
             {:plastic plastic :positions (count states)
              :after-ba (get-in (back turn) [:end :wires])
              :possible? (contains? (set (map :wires states)) [pulse 0 0])}))
         [#{} #{:a} #{:b} #{:a :b}])))

;; Two hands at the same turn. The clerk's pages stay outside the machine.
(def plus  (away (deal 3)))
(def minus (away (deal -3)))

(def hands
  {"plus" plus
   "minus" minus
   "nine-plus" (away (deal 3 {:pulse 9}))
   "nine-minus" (away (deal -3 {:pulse 9}))
   "stray" (away (deal 3 {:rule :truncate}))})

(defn repair
  "Pay for a second use of C and set both hinges by hand. The mechanic needs
   the old sign of A and the public matching convention. Return a fresh game."
  [turn positive?]
  (when-not (boolean? positive?)
    (throw (ex-info "Supply a sign." {})))
  (let [a (if positive? 3 -3)
        c (get-in turn [:settings :c])]
    (play (assoc turn :spent (disj (:spent turn) :c)
                 :settings {:a a :b (if (neg? c) a (- a)) :c c}
                 :plastic #{} :keep nil :bit nil))))

(defn retrace
  "Use the bit left at home or offer the mechanic a sign yourself.
   The new hand at the turn records the repair. For the five-contact trip."
  ([home] (retrace home (:bit home)))
  ([home positive?]
   (let [out (then (play home) :a :b)
         in (then (repair (:end out) positive?) :b :c :a)]
     [out in])))

(defn help []
  (println "A, C, B. The use of C has expired. Try to get home.")
  (println "  (show plus)                         (show minus)")
  (println "  (= (:end plus) (:end minus))        (show (then plus :b :a))")
  (println "  (census)                            (show (wind plus 9))")
  (println "  (show (back (hands \"nine-minus\")))    (doc retrace)")
  (println "  examples/agnesi/README.md"))

(comment
  (show (back (away (deal 3 {:rule :truncate}))))
  (show (then (away (deal 3 {:once #{} :plastic #{}})) :b :c :a))
  (show (then (away (deal 3 {:once #{}})) :b :c :a))
  (def marked (trip (deal -3 {:keep :a})))
  (mapv show (retrace (:end marked)))
  (save! "local/marked.edn" marked)
  (open-game "examples/agnesi/plus.edn"))
