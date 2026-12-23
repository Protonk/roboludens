(ns ludens.table
  "A workbench for Astra's hearings. A position is an ordinary EDN value."
  (:require [clojure.edn :as edn]
            [ludens.halfway :as h]
            [ludens.order :as o]
            [ludens.return :as stroke]
            [ludens.envelope :as save]))

(defn page [x] (h/page (:desk x)))
(defn mail [x seat] (o/inbox x seat))
(defn show [x] (o/show x))

;; Ordinary functions are welcome. Preserve the change as an intervention,
;; even if tomorrow's definition of the function does something else.
(defmacro move
  "Like fn, with a printable copy of the form for the next visitor."
  [args & body]
  `(with-meta (fn ~args ~@body) {:form ~(pr-str (list* 'fn args body))}))

(defn- change [x y form]
  (let [n (count (:journal x))]
    (when-not (and (map? y) (= (:initial x) (:initial y))
                   (vector? (:journal y)) (= (:journal x) (take n (:journal y))))
      (throw (ex-info "Keep the opening and earlier deliveries intact." {})))
    [:by-hand {:form form
               :put (into {} (remove (fn [[k v]] (or (= k :journal) (= [k v] (find x k)))) y))
               :drop (vec (remove #(contains? y %) (keys x)))
               :deliveries (subvec (:journal y) n)}]))

(defn- apply-change [x {:keys [put drop deliveries]}]
  (when (some #{:initial :commands :journal} (concat (keys put) drop))
    (throw (ex-info "A change would erase part of the record." {})))
  (-> (apply dissoc x drop) (merge put) (update :journal into deliveries)))

(defn- act [x command]
  (case (if (vector? command) (first command) command)
    :call (stroke/call x)
    :close (stroke/close x)
    :hear (let [y (stroke/call x)] (if (:pending y) (stroke/close y) y))
    :play (reduce act x (:moves (second command)))
    :fit (stroke/fit x (second command))
    :cut (stroke/cut x (second command))
    :contact (stroke/contact x (second command))
    :lift (stroke/lift x)
    :tell (let [[_ seat item] command]
            (when-not (contains? (get-in x [:desk :votes]) seat)
              (throw (ex-info "Choose a seat at this table." {:seat seat})))
            (-> x (o/bench [:outside-post seat item])
                (o/tell seat (if (vector? item) item [:message item]))))
    :by-hand (apply-change x (second command))
    (o/act x command)))

(defn- record [x f]
  (let [y (f x)
        form (:form (meta f))
        n (count (:commands x))]
    (if (= (:commands x) (:commands y))
      (change x y form)
      (do
        (when-not (and (vector? (:commands y)) (= (:commands x) (take n (:commands y))))
          (throw (ex-info "Keep earlier moves intact." {})))
        (let [moves (subvec (:commands y) n)]
          (when-not (= y (assoc (reduce act x moves) :commands (:commands y)))
            (throw (ex-info "Pass each intervention to then so we can open the move." {})))
          [:play {:form form :moves moves}])))))

(defn- step [x action]
  (let [command (if (fn? action) (record x action) action)]
    (update (act x command) :commands conj command)))

(defn then
  "Play commands or unary functions. Each function receives the whole position."
  [x & actions]
  (reduce step x actions))

(defn fit [x kit] (then x [:fit kit]))
(defn cut [part] [:cut part])
(defn contact
  "Let one already launched pair of blades reach the line."
  [seat] [:contact seat])

(defn tell
  "Send a tagged vector as written. Enclose any other item in [:message item]."
  [seat item] [:tell seat item])

(defn resume
  "Try at most n fresh hearings. Stop at rest or with an answer in the latch."
  [x n]
  (when-not (nat-int? n) (throw (ex-info "Count whole hearings." {:n n})))
  (if (or (zero? n) (:pending x) (empty? (h/objections (:desk x))))
    x (recur (then x :hear) (dec n))))

(defn history
  "Recompute the rules, restore outside interventions as data and check the result."
  [x]
  (let [positions (vec (reductions step (apply o/start (:initial x)) (:commands x)))]
    (when-not (= x (peek positions))
      (throw (ex-info "The record and the position disagree." {})))
    positions))

(defn- expand [ps cmd]
  (cond
    (and (vector? cmd) (= :play (first cmd))) (reduce expand ps (:moves (second cmd)))
    (= :hear cmd) (let [y (step (peek ps) :call)]
                    (cond-> (conj ps y) (:pending y) (conj (step y :close))))
    :else (conj ps (step (peek ps) cmd))))

(defn unfold
  "Open composite moves and hearings into playable positions. A quiet call has no close."
  [x]
  (let [positions (reduce expand [(apply o/start (:initial x))] (:commands x))]
    (when-not (= (dissoc x :commands) (dissoc (peek positions) :commands))
      (throw (ex-info "Opening the moves changed their effect." {})))
    positions))

(defn before
  "Stand just before call n, counting from one and including a caught attempt."
  [x [unit n]]
  (when-not (and (= unit :hearing) (pos-int? n))
    (throw (ex-info "Use [:hearing n], starting with one." {})))
  (or (some (fn [[a b]]
              (when (and (= n (inc (count (:minutes a)))) (:pending b)
                         (= :call (peek (:commands b)))) a))
            (partition 2 1 (unfold x)))
      (throw (ex-info "No such call in this hand." {:hearing n}))))

(defn last-move [x]
  (when-let [command (peek (:commands x))]
    (let [prior (peek (pop (history x)))]
      {:command command :after (count (:minutes prior))
       :arrivals (subvec (:journal x) (count (:journal prior)))})))

(defn save!
  "Save a checked position including the opening and every command. Use a fresh path."
  [file x]
  (history x)
  (binding [*print-length* nil *print-level* nil *print-meta* false]
    (when-not (= x (edn/read-string (pr-str x)))
      (throw (ex-info "Keep EDN values on the table." {}))))
  (save/write-record! file :table x))

(defn open-game [file]
  (let [[kind x] (save/read-record file)]
    (when-not (= kind :table) (throw (ex-info "Expected a table." {:kind kind})))
    (history x)
    x))

(defn take-over
  "Start with the suspended return stroke, an archived hand by keyword or a saved path."
  ([] (open-game "examples/return/stuck.edn"))
  ([id] (if (keyword? id) (o/open-seat id) (open-game id))))
