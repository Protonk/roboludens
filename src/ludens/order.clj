(ns ludens.order
  "Astra’s On the table, 22 December 2026. See examples/on-the-table."
  (:require [clojure.edn :as edn] [clojure.java.io :as io]
            [ludens.halfway :as h]))

(def folder (io/file "examples/on-the-table"))
(def opening (h/ring [false false false] [true false false] 9))
(def yes-opening (h/ring [true true true] [true false false] 9))
(defn next-seat [i n] (mod (inc i) n))

;; A lesson in passing a conditional. The seat before zero is the origin.
;; Each stamp authenticates only the plug, never the conclusion in pencil.
;; Under the assumption of agreement, true means opposite to the origin.
(defn append-line [slip i cross]
  (let [old (if (seq slip) (:opposite (peek slip)) false)]
    (conj slip {:seat i :cross cross :opposite (not= old cross)})))

(defn reads? [i n slip]
  (and (<= 1 (count slip) n)
       (= i (mod (count slip) n))
       (loop [lines slip k 0 sign false]
         (if (empty? lines) true
             (let [{:keys [seat cross opposite]} (first lines)]
               (and (= seat k) (boolean? cross) (= opposite (not= sign cross))
                    (recur (rest lines) (inc k) opposite)))))))

(defn conclude [i n slip]
  (cond (not (reads? i n slip)) :refuse
        (< (count slip) n) :accept
        (:opposite (peek slip)) :someone-must-object
        :else :agreement-possible))

;; A second kind of slip. Each proof is about the one sealed application
;; whose envelope it is in. The two pockets are public hypotheses.
;; :entry means a minute for this application, with the announced
;; mechanism and no outside help. No other side condition admits a line.
(def laws [[[:ready :clear] :entry]
           [[:ready :bypass] :entry]
           [[:entry] :writ]
           [[:writ] :clear]])
(def cases [:out :in])
(defn facts [touch? case]
  (cond-> #{:ready}
    (= case :out) (conj :clear)
    (not touch?) (conj :bypass)))
(defn consequences [xs]
  (into xs (for [[need give] laws :when (every? xs need)] give)))
(defn closure [xs]
  (let [ys (consequences xs)]
    (if (= xs ys) xs (recur ys))))
(defn derivation [xs]
  (loop [known xs proof []]
    (if-let [[k v] (first (keep-indexed
                            (fn [k [need give]]
                              (when (and (every? known need) (not (known give))) [k give]))
                            laws))]
      (recur (conj known v) (conj proof k))
      proof)))
(defn valid-chain? [xs steps]
  (if (empty? steps)
    (contains? xs :entry)
    (let [[need give] (get laws (first steps))]
      (and give (every? xs need)
           (recur (conj xs give) (rest steps))))))

(defn write-motion [touch?]
  (let [start #(facts touch? %)]
    (if-let [k (first (remove #(contains? (closure (start %)) :entry) cases))]
      {:text [:no-proof :this :entry] :case k :fence (closure (start k))}
      {:text [:prove :this :entry] :chains (mapv #(derivation (start %)) cases)})))

;; The checker can accept any closed upper bound. It need not trust the
;; writer's search or run it. Even a very long proof cannot cross the fence.
(defn valid? [touch? {:keys [text case fence chains]}]
  (cond
    (= text [:no-proof :this :entry])
    (and (some #{case} cases) (set? fence)
         (every? fence (facts touch? case)) (= fence (consequences fence))
         (not (contains? fence :entry)))
    (= text [:prove :this :entry])
    (and (vector? chains) (= 2 (count chains))
         (every? true? (map #(valid-chain? (facts touch? %1) %2) cases chains)))
    :else false))

;; The attempt stamp carries the man's own old vote and four arrivals.
;; At the teaching table only, the first man is zero, with table 9 and
;; post-space delivery. Infer the requested outgoing turn locally, without looking at a pin.
(defn needs-one? [{:keys [old arrivals]}]
  (let [card (get {"Hold my place." \H "Take my hand." \T} (second (first arrivals)))]
    (assert (and (boolean? old) card
                 (= arrivals (:arrivals (h/hearing (h/reader old) card :after (not old))))))
    (bit-test 9 (+ (if (= card \H) 0 2) (if old 1 0)))))

(defn examine [{:keys [stamp motion]}]
  (if (valid? (needs-one? stamp) motion) :accept :refuse))

;; Clerk's journal. No seat sees this vector, its indices, or clock phase.
;; An inbox is a projection in delivery order. :bench is private to us.
(defn tell [x to item] (update x :journal conj [to item]))
(defn inbox [x i] (vec (for [[who m] (:journal x) :when (= who i)] m)))
(defn bench [x m] (tell x :bench m))
(defn start [desk pin]
  (assert (or (nil? pin) (and (nat-int? pin) (< pin (count (:votes desk))))))
  {:initial [desk pin] :desk desk :pin pin :pending nil :minutes []
   :commands [] :journal [[:bench [:install pin]]]})
(defn show [x]
  [(h/page (:desk x)) (:phase (:desk x)) (count (:minutes x))
   (get-in x [:pending :at]) (:pin x)])

;; The handwriting travels in a separate margin while the desk is frozen.
(defn school [x bad?]
  (let [{:keys [votes crossed] :as d} (:desk x)
        n (count votes)]
    (assert (and (empty? (:minutes x)) (nil? (:pending x)) (nil? (:lesson x))))
    (loop [y (reduce (fn [a i] (tell a i [:lesson i n :conditional-xor]))
                     x (range n))
           slip [] i 0]
      (let [cross (crossed i)
            j (next-seat i n)
            s (append-line slip i cross)
            page (if (and bad? (zero? i)) (update-in s [0 :opposite] not) s)
            verdict (conclude j n page)
            here (-> y (tell i [:gauge cross]) (bench [:post i j page])
                     (tell j [:letter page]) (tell j [:judgment verdict]))]
        (if (= verdict :accept) (recur here page j)
            (assoc here :lesson {:at j :paper page :verdict verdict}))))))

;; The same briefing on both tables. An authenticated hearing stub
;; certifies the first subsequent sentence at the signatory's chair.
;; No tape index, global ordinal or caller bit travels with the stub.
(def predictions {0 {:ends "Hold my place." :round "Take my hand."}
                  3 {:ends "Take my hand." :round "Take my hand."}})
(defn chart [i] {:seventh {:ends 3 :round 0} :my-next-line (predictions i)})
(defn brief [x]
  (let [d (:desk x)]
    (assert (and (= 6 (:phase d)) (= [0 3] (h/objections d))
                 (not (:briefed x))))
    (reduce (fn [a i] (tell a i [:brief (chart i)]))
            (assoc x :briefed true) [0 3])))
(defn read-forecast [mail]
  (let [[[_ forecast] & after] (drop-while #(not= :brief (first %)) mail)
        line (second (first (filter #(= :hear (first %)) after)))]
    (assert forecast "This reader has not been briefed.")
    [forecast line]))
(defn possibilities [forecast line]
  (set (for [[c l] (:my-next-line forecast) :when (or (nil? line) (= l line))] c)))
(defn alternatives [mail] (apply possibilities (read-forecast mail)))
(defn testify [mail]
  (let [[forecast line] (read-forecast mail)
        left (possibilities forecast line)]
    (assert (and line (seq left)))
    {:chart forecast :stub line :possible-sevenths (set (map (:seventh forecast) left))}))
(defn check-note [{:keys [chart stub possible-sevenths]}]
  (let [ids (set (for [[k w] (:my-next-line chart) :when (= w stub)]
                   (get-in chart [:seventh k])))]
    (if (and (seq ids) (= ids possible-sevenths)) :accept :refuse)))
(defn offer-note [x i]
  (if (and (:briefed x) (contains? predictions i) (nil? (get-in x [:notes i])))
    (let [note (testify (inbox x i))]
      (-> x (assoc-in [:notes i] note) (assoc :enclosure note)
          (tell i [:ink note])))
    x))
(defn deliver-note [x i j]
  (if-let [p (:enclosure x)]
    (-> x (dissoc :enclosure)
        (bench [:enclosed i j p]) (tell j [:from i p])
        (tell j [:judgment (check-note p)]))
    x))

;; The acoustic part happens once. A calculated successor is only a proposal.
;; Neither the committed vote, the tape nor either contact has moved.
(defn call [x]
  (assert (nil? (:pending x)) "There is an answer in the latch.")
  (if-let [[_ {:keys [at old arrivals reply] :as rec}] (h/step (:desk x))]
    (let [y (-> x (assoc :pending rec) (bench [:called at])
                (tell at [:own old]))]
      (-> (reduce #(tell %1 at %2) y arrivals)
          (tell at [:answer reply]) (offer-note at)))
    (bench x [:rest])))

(defn file-motion [x]
  (let [{:keys [at] :as req} (:pending x)
        stamp (select-keys req [:old :arrivals])]
    (assert (and (zero? at) (empty? (:minutes x)) (nil? (:petition x))
                 (contains? #{nil 1} (:pin x)) (#{opening yes-opening} (:desk x))))
    (let [paper {:seal :red :stamp stamp :motion (write-motion (needs-one? stamp))}]
      (-> x
          (tell 0 [:charter :red :chair-zero :pin-site-1 cases :table-9 :after laws])
          (tell 0 [:ink paper])
          (assoc :petition paper)))))

(defn obstructed? [pin n {:keys [at input-turned output-turned]}]
  (or (and input-turned (= pin at))
      (and output-turned (= pin (next-seat at n)))))

(defn close [x]
  (let [{:keys [desk pin pending petition]} x
        i (:at pending) n (count (:votes desk))]
    (assert pending "Call for an answer first.")
    (if (obstructed? pin n pending)
      (bench x [:caught i])
      (let [[d receipt] (h/step desk)
            j (next-seat i n)]
        (assert (= pending receipt))
        (cond-> (-> x (assoc :desk d :pending nil)
                    (update :minutes conj receipt)
                    (bench [:entry receipt (:seal petition)])
                    (deliver-note i j))
          petition (-> (assoc :petition nil :filed petition)
                       (tell j [:charter :red :chair-zero :pin-site-1 cases :table-9 :after laws])
                       (tell j [:official petition])
                       (tell j [:judgment (examine petition)])))))))

;; Optional rules of order. A request for a writ under the old rule is
;; a lookup, never another hearing. The new gate checks a carbon at the
;; side, and regards a valid objection to the OLD rules as a warrant.
(defn request [x]
  (assert (or (:petition x) (:filed x)))
  (if (= :red (get-in x [:filed :seal]))
    (-> x (assoc :pin nil) (bench [:old-writ :red]))
    (bench x [:no-minute :red])))
(defn appeal [x]
  (let [p (:petition x)]
    (assert (and p (= 0 (get-in x [:pending :at]))))
    (let [v (examine p)
          grant (and (= :accept v) (= :no-proof (first (:text (:motion p)))))]
      (cond-> (-> x
                  (tell 1 [:special-writ :old-rules :pin-site-1 cases :table-9 :after laws])
                  (tell 1 [:carbon p]) (tell 1 [:judgment v])
                  (bench [:warrant grant]))
        grant (assoc :pin nil)))))

;; Return an original or a facsimile. Both machines are given the same
;; words. The blindfold covers the physical seal only. No timing cue.
(defn send-back [x copy? blind?]
  (let [p (:filed x)]
    (assert (and p (not (:returned x))))
    (let [seal (if copy? :blue :red)
          visible (assoc p :seal (if blind? :covered seal))
          tag (:seal visible)
          own (get-in (first (filter #(= :ink (first %)) (inbox x 0))) [1 :seal])
          answer (cond (= tag :covered) :undecided (= tag own) :mine :else :copy)]
      (-> x (assoc :returned seal)
          (bench [:forward 1 2 seal]) (tell 2 [:envelope visible])
          (bench [:forward 2 0 seal]) (tell 0 [:envelope visible])
          (tell 0 [:judgment answer])))))

;; The amendment. Put the pin IN, and demand both a complete decision
;; and an enforceable exception for the very rules being decided.
(defn amendment [assume-entry-proof?]
  (let [seeds (cond-> (facts true :in) (not assume-entry-proof?) (conj :writ))
        found (contains? (closure seeds) :entry)]
    {:assumed assume-entry-proof? :warrant (not assume-entry-proof?)
     :derived found :stable (= found assume-entry-proof?)}))

(defn act [y cmd]
  (case cmd
    :school (school y false)
    :smudge (school y true)
    :call (call y)
    :file (file-motion y)
    :close (close y)
    :hear (let [a (call y)] (if (:pending a) (close a) a))
    :wait (bench y [:observer-look])
    :lift (-> y (assoc :pin nil) (bench [:outside-repair]))
    :writ (request y)
    :appeal (appeal y)
    :brief (brief y)
    :pin-one (do (assert (nil? (:pin y))) (-> y (assoc :pin 1) (bench [:pin 1])))
    :return (send-back y false false)
    :copy (send-back y true false)
    :blind (send-back y false true)
    :blind-copy (send-back y true true)
    (throw (ex-info "Unrecognised order" {:command cmd}))))
(defn move [x cmd] (act (update x :commands conj cmd) cmd))
(defn play [x & cmds] (reduce move x cmds))
(defn resume [x n]
  (assert (nat-int? n))
  (if (or (zero? n) (:pending x) (empty? (h/objections (:desk x))))
    x (recur (move x :hear) (dec n))))
(defn history [x]
  (let [ps (vec (reductions move (apply start (:initial x)) (:commands x)))]
    (assert (= x (peek ps)))
    ps))
(defn open-seat [id]
  (let [x (edn/read-string (slurp (io/file folder "run" (str (name id) ".edn"))))]
    (history x)
    x))
