(ns hand
  "A string through Three's hand, and a pair of scissors.
   From the checkout: ./play <this file> [a fresh directory for the hands]"
  (:require [clojure.java.io :as io]
            [ludens.return :as stroke :refer [possible-sevenths]]
            [ludens.table :refer :all]))

(load-file "examples/return.clj")
(alias 'r 'return)

;; ---------------------------------------------------------------- helpers

(defn private-record [x] (mapv #(mail x %) (range 6)))
(defn three [x] (possible-sevenths (mail x 3)))
(defn seats-differing [x y] (vec (for [i (range 6) :when (not= (mail x i) (mail y i))] i)))
(defn prefix? [short long]
  (every? (fn [i] (let [s (mail short i) l (mail long i)]
                    (and (<= (count s) (count l)) (= s (subvec l 0 (count s))))))
          (range 6)))

(defn arrival
  "When the first item of this kind reached the seat. Counts minutes entered,
   and calls to Zero and One since the instruments were fitted at six."
  [x seat kind]
  (let [j (:journal x)
        k (first (keep-indexed (fn [k [to [what]]] (when (and (= to seat) (= what kind)) k)) j))]
    (when k
      (let [before (subvec j 0 k)
            fitted (or (first (keep-indexed (fn [n [to [what]]] (when (and (= to :bench) (= what :fit)) n)) before))
                       (count before))
            since (subvec before fitted)
            by (some #(when (> (count (:journal %)) k) (peek (:commands %))) (unfold x))]
        {:journal k
         :minutes (count (filter #(= [:bench :entry] [(first %) (first (second %))]) before))
         :by (if (vector? by) (first by) by)
         :zero-or-one-called-since-six (vec (for [[to [what i]] since :when (and (= to :bench) (= what :called) (#{0 1} i))] i))}))))

(defn at-four
  "Play hearings until Four's answer is in the latch, before any close."
  [x]
  (loop [y x n 0]
    (cond (= 4 (get-in y [:pending :at])) y
          (or (:pending y) (> n 8)) y
          :else (let [z (then y :call)]
                  (if (or (= 4 (get-in z [:pending :at])) (nil? (:pending z)))
                    z (recur (then z :close) (inc n)))))))

(def rooms [r/ends r/round])
(defn both [f] (mapv f rooms))

(def kits
  (merge r/kits
         {:held {:carbon true :string :short :hand 3}
          :shears {:carbon true :string :short :hand 3 :shears true}
          :bare-hand {:string :short :hand 3 :shears true}
          :working-hand {:string :working :hand 3}
          :loose-hand {:string :loose :hand 3}}))

(def hands (into {} (for [[k kit] kits] [k (both #(r/deal % kit))])))

(defn line [& xs] (apply prn xs))

;; ------------------------------------------------- 1. a verb, halfway open

(def snip (move [x] (then x (cut :string) :close)))
(def there (then r/here snip))
(def opened (unfold there))
(def halfway (peek (pop opened)))

(println "\n## Snip")
(line :pages (mapv show (take-last 3 opened)))
(line :history-lists-halfway? (boolean (some #{halfway} (history there))))
(line :halfway-is-a-plain-cut? (= (dissoc halfway :commands) (dissoc (then r/here (cut :string)) :commands))
      :its-commands-unfold-each-hearing (take-last 4 (:commands halfway)))
(line :three-after (three there) :countersign (peek (mail there 3)))

(def report (then halfway (tell 3 [:string :cut]) :close))
(def silent (then halfway (cut :carbon) :close))
(def retied (then halfway (move [x] (assoc-in x [:kit :string] :working)) :close))
(def disarmed (then halfway (move [x] (assoc x :catch :waiting)) :close))
(def from-here (then r/here (cut :carbon) (cut :string) :close))
(def lifted-instead (then r/here :lift :close))
(line :report (three report) (take-last 2 (mail report 3)) (arrival report 3 :string))
(line :silent (three silent) :same-seats-as-two-cuts-from-here (= (private-record silent) (private-record from-here)))
(line :retied (three retied) :pin (:pin retied) :same-desk-as-retie-from-here
      (= (:desk retied) (:desk (then r/here (move [x] (assoc-in x [:kit :string] :working)) :close))))
(line :disarmed (three disarmed) (:catch disarmed))
(line :lift-instead-of-cut (show lifted-instead) (three lifted-instead)
      :seats-at-entry-same-as-snip (= (private-record lifted-instead) (private-record there)))

;; ------------------------------------------------- 2. Another pair

(println "\n## Both rooms at six, ordered Ends, Round")
(line :pages (mapv page [r/a r/b]) :three-same (= (mail r/a 3) (mail r/b 3)))
(line :one-has (mapv #(-> (mail % 1) pop peek last :possible-sevenths) [r/a r/b]))

(def appointment
  "Fit the carbon and a short string. Cut the string when Four is in the latch."
  (both #(-> (fit % {:carbon true :string :short}) at-four (then (cut :string) :close) (resume 1))))

(doseq [k [:original :pencil :carbon :string :loose :short :short-pencil
           :held :shears :bare-hand :working-hand :loose-hand]]
  (let [[e o] (hands k)]
    (line k :three [(three e) (three o)] :ends (show e) :round (show o)
          :evidence (some (fn [kind] (when-let [a (arrival e 3 kind)] [kind a]))
                          [:pencil :tug :countersigned]))))
(line :appointment :three (mapv three appointment) :ends (show (first appointment))
      :seats-same-as-carbon-played-on (mapv #(= (private-record (resume %1 30)) (private-record (resume %2 30))) appointment (hands :carbon)))

;; Three's scissors leave Four's answer in the latch. Close it and go on.
(def shears-on (mapv #(resume (if (:pending %) (then % :close) %) 30) (hands :shears)))
(line :shears-closed (mapv show shears-on) (mapv three shears-on)
      :three-ends-tail (take-last 3 (mail (first (hands :shears)) 3))
      :countersign (arrival (first shears-on) 3 :countersigned))

;; ------------------------------------------------- 3. Who can tell?

(println "\n## Who can tell the string was cut?")
(defn cut-at [six kit when]
  (let [x (fit six kit)]
    (case when
      :never (resume x 30)
      :six (resume (then x (cut :string)) 30)
      :after-three (resume (then (resume x 1) (cut :string)) 30)
      :four-latch (resume (then (at-four x) (cut :string) :close) 30)
      :bound (let [y (resume x 30)]
               (if (= [:bench [:bound 4]] (peek (:journal y)))
                 (resume (then y (cut :string) :close) 30) y)))))
(doseq [[room six] [[:ends r/ends] [:round r/round]]]
  (let [ctrl (resume (fit six {:carbon true}) 30)]
    (doseq [[kit whens] [[{:carbon true :string :short} [:never :six :after-three :four-latch :bound]]
                         [{:carbon true :string :working} [:never :six :four-latch]]]
            w whens]
      (let [x (cut-at six kit w)]
        (line room (:string kit) w (show x) :seats-unlike-no-string (seats-differing x ctrl)
              :only-lacks (prefix? x ctrl) :only-adds (prefix? ctrl x))))))

(def held (first (hands :held)))
(def held-cut (then held (cut :string) :close))
(def held-lifted (then held :lift :close))
(line :held-three (three held) (show held) (:tension held))
(line :cut-or-lift-at-entry :same-seats (= (private-record held-cut) (private-record held-lifted))
      :three (take-last 3 (mail held-cut 3)))
(def cut-on (resume held-cut 30))
(def lift-on (resume held-lifted 30))
(line :cut-on (show cut-on) :lift-on (show lift-on) :cut-is-prefix-of-lift (prefix? cut-on lift-on)
      :one-learns-of-lift (arrival lift-on 1 :from))
(def own-cut-on (resume (then (first (hands :shears)) :close) 30))
(line :own-scissors :three (take-last 3 (mail own-cut-on 3)) :seats-unlike-visitor-cut (seats-differing own-cut-on cut-on))

;; ------------------------------------------------- 4. Trials that failed

(println "\n## Kept although they did not work")
(def by-count
  "Appointment by count: cut the string once eight minutes are entered."
  (move [x] (if (and (= 8 (count (:minutes x))) (get-in x [:kit :string])) (then x (cut :string)) x)))
(def counted (both #(reduce (fn [y _] (resume (then y by-count) 1)) (fit % {:carbon true :string :short}) (range 6))))
(line :by-count (mapv show counted) (mapv three counted)
      :cut-made (mapv #(boolean (some #{[:bench [:cut :string]]} (:journal %))) counted))
(def told (then (first (hands :short)) (tell 3 [:tug :string-tugs])))
(line :tug-by-post-without-term (three told) (take-last 2 (:journal told)))
(line :loose-hand (mapv three (hands :loose-hand)) :four-returned-in-ends
      (stroke/return-stroke? (get-in (first (hands :loose-hand)) [:minutes 7])))

;; Three's later hearings happen only in Ends, once the working string pulls the pin.
(def later (mapv #(resume % 50) [r/a r/b]))
(let [[e o] later
      k (count (take-while true? (map = (mail e 3) (mail o 3))))
      extra (get (mail e 3) k)
      j (nth (keep-indexed (fn [n [to m]] (when (= to 3) n)) (:journal e)) k)
      calls (for [[to [what i]] (subvec (:journal e) 0 j) :when (and (= to :bench) (= what :called))] i)]
  (line :later-hearing extra :minutes-before (count (filter #(= :entry (first (second %)))
                                                           (filter #(= :bench (first %)) (subvec (:journal e) 0 j))))
        :calls-since-six (vec (drop 6 calls))))

;; The same string in another hand. Give identical players identical means.
(def in-ones-hand (both #(r/deal % {:string :short :hand 1})))
(line :one-holds (mapv #(possible-sevenths (mail % 1)) in-ones-hand) (arrival (first in-ones-hand) 1 :tug))

;; ------------------------------------------------- 5. Keep the hands

(def kept
  (array-map
   "there" there, "halfway" halfway, "halfway-report" report, "halfway-silent" silent,
   "halfway-retied" retied, "lifted-instead" lifted-instead,
   "short-ends" (first (hands :short)), "short-round" (second (hands :short)),
   "held-ends" held, "held-round" (second (hands :held)),
   "shears-ends" (first (hands :shears)), "shears-round" (second (hands :shears)),
   "shears-ends-closed" (first shears-on), "shears-round-on" (second shears-on),
   "bare-hand-ends" (first (hands :bare-hand)), "bare-hand-round" (second (hands :bare-hand)),
   "appointment-ends" (first appointment), "appointment-round" (second appointment),
   "held-cut" held-cut, "held-lifted" held-lifted, "held-cut-on" cut-on, "held-lifted-on" lift-on,
   "by-count-ends" (first counted), "by-count-round" (second counted),
   "told-tug" told, "loose-hand-ends" (first (hands :loose-hand)),
   "ones-hand-ends" (first in-ones-hand), "ones-hand-round" (second in-ones-hand)))

(doseq [[k x] kept]
  (assert (= x (peek (history x))) k)
  (assert (= (dissoc x :commands) (dissoc (peek (unfold x)) :commands)) k))
(line :checked (count kept))

(when-let [dir (first *command-line-args*)]
  (doseq [[k x] kept
          :let [file (str (io/file dir (str k ".edn")))]]
    (save! file x)
    (assert (= x (take-over file)) k))
  (line :saved (count kept) :in dir))
