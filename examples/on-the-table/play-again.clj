(ns return-to-order
  "From the checkout use ./play /path/to/on-the-table/play-again.clj
   Supply a fresh directory as the final argument to save another run."
  (:require [ludens.order]))
(in-ns 'ludens.order)
;; Baseline, then the same three requests with the mechanic in the room.
(def hand (h/play opening 3))
(def pages (mapv h/page (h/replay hand)))
(assert (= ["!.." ".!." "..!" "!.."] pages))
(prn :bare pages (first (:log hand)))
(defn introduce [d pin] (play (start d pin) :school :call :file))
(def free (introduce opening nil))
(def fixed (introduce opening 1))
(def heard (move free :close))
(def caught (move fixed :close))
(def lap (resume heard 2))
(def waiting (play caught :wait :wait :writ :close))
(def naked (resume (start opening nil) 3))
(def lifted (play caught :lift :close :hear :hear))
(def carbon (move caught :appeal))
(def admitted (play carbon :close :hear :hear))
(def smudged (play (start opening nil) :smudge))
(def yes (introduce yes-opening 1))
(def yes-heard (move yes :close))

(assert (= (:log hand) (:minutes lap) (:minutes lifted) (:minutes admitted) (:minutes naked)))
(assert (= (:end hand) (:desk lap) (:desk lifted) (:desk admitted) (:desk naked)))
(assert (= :someone-must-object (get-in free [:lesson :verdict])))
(assert (= (nth (inbox free 1) 2) [:judgment :accept]))
(assert (= (nth (inbox smudged 1) 2) [:judgment :refuse]))
(assert (= (get-in free [:petition]) (get-in caught [:petition]) (:filed heard)))
(assert (= (inbox heard 0) (inbox caught 0) (inbox waiting 0) (inbox carbon 0)))
(assert (= (inbox heard 2) (inbox caught 2)))
(assert (not= (inbox heard 1) (inbox caught 1)))
(assert (= (last (inbox heard 1)) [:judgment :accept]))
(assert (= (last (inbox carbon 1)) [:judgment :accept]))
(assert (= (:desk caught) (:desk waiting) opening))
(assert (empty? (:minutes waiting)))
(assert (and (= (:pending caught) (:pending waiting)) (nil? (:pending heard))))
(assert (= 1 (:pin yes-heard)))
(assert (= :prove (get-in yes [:petition :motion :text 0])))
(assert (= [:judgment :accept] (last (inbox yes-heard 1))))
(assert (= :refuse (examine (assoc (:petition yes) :motion (get-in free [:petition :motion])))))
(assert (= :refuse (examine (assoc (:petition free) :motion (get-in yes [:petition :motion])))))
(assert (= :refuse (examine (update-in (:petition free) [:motion :fence] conj :clear))))
(assert (= (:arrivals (:pending free)) (get-in (move lap :call) [:pending :arrivals])))
(assert (= (dissoc (:pending free) :phase) (dissoc (:pending (move lap :call)) :phase)))
(assert (not= opening (:desk lap)))
(assert (= (inbox (move lap :blind) 0) (inbox (move lap :blind-copy) 0)))
(assert (not= (inbox (move lap :return) 0) (inbox (move lap :copy) 0)))
(assert (= [:judgment :mine] (last (inbox (move lap :return) 0))))
(assert (= [:judgment :copy] (last (inbox (move lap :copy) 0))))

;; Independent finite checks. Enumerate every Boolean interpretation
;; of the five marks, not proofs up to an arbitrary length.
(defn subsets [elts]
  (reduce (fn [acc a] (into acc (map #(conj % a) acc))) [#{}] elts))
(def universe [:ready :clear :bypass :writ :entry])
(defn models [seeds]
  (for [s (subsets universe) :when (and (every? s seeds)
              (every? (fn [[body head]] (or (not (every? s body)) (s head))) laws))] s))
(doseq [touch [true false] case cases]
  (let [premises (facts touch case) ms (models premises)
        entry? (every? #(contains? % :entry) ms)]
    (assert (seq ms))
    (assert (= entry? (contains? (closure premises) :entry)
               (valid-chain? premises (derivation premises))
               (or (not touch) (= case :out))))))
(assert (not-any? :stable (map amendment [true false])))
(prn :without-an-epoch (mapv amendment [false true]))

;; Check every three-seat setting under both cards. A single H or T
;; repeated is a test fixture, never substituted into the played hands.
(defn bits [m] (mapv #(bit-test m %) (range 3)))
(def census
  (vec (for [v (range 8) c (range 8) card ["H" "T"]
             :let [d (h/ring (bits v) (bits c) 9 {:tape card})
                   sch (move (start d nil) :school)
                   odd (odd? (count (filter true? (bits c))))
                   pp (move (start d 1) :call)
                   cc (when (:pending pp) (move pp :close))]]
         (do
           (assert (= odd (odd? (count (h/objections d)))
                      (= :someone-must-object (get-in sch [:lesson :verdict]))))
           (if-not cc :rest
             (let [d2 (:desk cc)]
               (if (:pending cc)
                 (do (assert (= d2 d)) :caught)
                 (do (assert (= (get-in d [:crossed 1]) (get-in d2 [:crossed 1])))
                     (assert (= d2 (first (h/step d))))
                     (assert (= odd (odd? (count (h/objections d2)))))
                     :heard))))))))
(prn :three-seats (frequencies census))
(doseq [x [fixed caught waiting heard lap lifted carbon admitted yes-heard]]
  (prn :table (show x)))
(prn :slip (:petition free))
(prn :same-page-other-votes (:petition yes))

;; Start with the archived six hearings, not a freshly imagined audience.
(defn archive [name]
  (edn/read-string (slurp (str "local/halfway.qrUry9R7/" name ".edn"))))
(defn six [stem]
  (let [g (archive (str "run/" stem))
        d (archive (str stem "-six"))
        x (resume (start (:start g) nil) 6)]
    (assert (= d ((h/replay g) 6) (:desk x)))
    (assert (= (subvec (:log g) 0 6) (:minutes x)))
    x))
(def ends (six "joined"))
(def round (six "round"))
(def sevens [(move ends :hear) (move round :hear)])
(assert (= (:minutes ends) (:minutes round)))
(assert (= (dissoc (:desk ends) :caller) (dissoc (:desk round) :caller)))
(assert (= [3 0] (mapv #(get-in % [:minutes 6 :at]) sevens)))
(defn jam [x] (resume (play x :pin-one :brief) 16))
(def a (jam ends))
(def b (jam round))
(assert (= [["!....!" 8 8 0 1] ["!..!.." 12 12 0 1]] (mapv show [a b])))
(assert (= (inbox a 3) (inbox b 3)))
(assert (= [:hear "Take my hand."] (nth (inbox a 3) 8)))
(assert (= [:hear "Hold my place."] (nth (inbox a 0) 8)))
(assert (= [:hear "Take my hand."] (nth (inbox b 0) 8)))
(assert (= [#{:ends} #{:round}] (mapv #(alternatives (inbox % 0)) [a b])))
(assert (= #{:ends :round} (alternatives (inbox a 3))))
(doseq [x [a b]]
  (prn :six (show x) :zero (alternatives (inbox x 0))
       :three (alternatives (inbox x 3))))
(assert (= (mapv :at (:minutes ends)) [0 3 4 1 2 5]))
(assert (= (mapv :at (drop 6 (:minutes a))) [3 4]))
(assert (= (mapv :at (drop 6 (:minutes b))) [0 3 4 1 2 5]))
(assert (= (mapv #(get-in % [:pending :card]) [a b]) [\H \T]))

;; The writer at zero has correctly identified the seventh in each case.
;; In only one can his next neighbour check the proof.
(assert (= #{3} (get-in a [:enclosure :possible-sevenths])))
(assert (= #{0} (get-in b [:notes 0 :possible-sevenths])))
(assert (= (get-in a [:notes 3]) (get-in b [:notes 3])))
(assert (= #{0 3} (get-in a [:notes 3 :possible-sevenths])))
(assert (= :refuse (check-note (assoc (get-in a [:notes 3]) :possible-sevenths #{3}))))
(defn letters-from [x i j]
  (mapv last (filter #(and (= :from (first %)) (= i (second %))) (inbox x j))))
(assert (empty? (letters-from a 0 1)))
(assert (= [(get-in b [:notes 0])] (letters-from b 0 1)))
(assert (= (letters-from a 3 4) (letters-from b 3 4) [(get-in a [:notes 3])]))
(def reopened (play a :lift :close))
(assert (= [(:enclosure a)] (letters-from reopened 0 1)))
(assert (= (inbox a 0) (inbox reopened 0)))
(assert (every? #(= :accept (check-note %)) (concat (vals (:notes a)) (vals (:notes b)))))
;; Taking away the briefing cannot change the desk or select a new caller.
(doseq [[d stuck] [[ends a] [round b]]]
  (let [bare (resume (move d :pin-one) 16)]
    (assert (= (select-keys bare [:desk :minutes :pending])
               (select-keys stuck [:desk :minutes :pending])))))
(assert (apply = (map #(inbox (resume (move % :pin-one) 16) 3) [ends round])))
(def positions
  {:bare naked :smudge smudged :free-before free :pin-before fixed
   :caught caught :waited waiting :heard heard :lap lap :called-again (move lap :call)
   :lifted lifted :carbon carbon :admitted admitted
   :yes-before yes :yes-heard yes-heard
   :return (move lap :return) :copy (move lap :copy)
   :blind (move lap :blind) :blind-copy (move lap :blind-copy)
   :ends ends :round round :seven-ends (first sevens) :seven-round (second sevens)
   :ends-caught a :round-caught b :ends-opened reopened
   :ends-unbriefed (resume (move ends :pin-one) 16)
   :round-unbriefed (resume (move round :pin-one) 16)})
(def out (first *command-line-args*))
(when out (assert (.mkdir (io/file out)) "Choose a fresh directory."))
(doseq [[id x] positions]
  (history x)
  (if out
    (let [f (io/file out (str (name id) ".edn"))]
      (assert (.createNewFile f))
      (spit f (prn-str x))
      (assert (= x (edn/read-string (slurp f)))))
    (assert (= x (open-seat id)) (str "Recheck " id))))
(prn :checked (count positions))
