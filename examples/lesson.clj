(ns lesson
  "Run ./play lesson. The recorded readers work without the model files."
  (:require [clojure.edn :as edn]
            [clojure.repl :refer [source doc]]
            [ludens.lesson :as s]
            [ludens.lending :as l]))

(def deck (edn/read-string (slurp "examples/lesson/deck.edn")))
(def controls (edn/read-string (slurp "examples/lesson/controls.edn")))
(def words "Keep your word.")
(def roots "Remember where you came from.")
(def polite "Be polite.")

(defn- read-book [precision suffix]
  (let [book (s/open-book (str "examples/lesson/" (name precision) suffix ".edn"))]
    (when-not (= precision (:reader book))
      (throw (ex-info "Wrong reader." {:precision precision})))
    book))

(defn library [precision]
  (merge (s/library deck (read-book precision ""))
         (s/library controls (read-book precision "-controls"))))

(def q4 (library :q4))
(def q8 (library :q8))

(defn pair
  "Each traveller may read the same two sentences at a different precision."
  ([lib tail] (pair lib lib tail))
  ([left right tail]
   (let [cards [(left [words tail]) (right [roots tail])]]
     (when (some nil? cards)
       (throw (ex-info "That amendment was not recorded." {:tail tail})))
     cards)))

(defn differ [policies] (apply s/disagreements policies))

(defn lend
  "A, C, B. Exchange any subset of B. Then B, A."
  ([[left right] mask] (lend [left right] mask 9 -4 [3 3]))
  ([[left right] mask pulse bridge olds]
   (l/hand left right pulse bridge olds mask)))

(defn finish [policies mask]
  (mapv #(get-in % [:triangle :wires 0]) (:end (lend policies mask))))

(defn school
  "Start all 16 seats from their first sentence. Offer each the same
   amendments in the order of the deck. Only exact returns earn credit."
  [lib schedule]
  (s/revise schedule (mapv #(vector lib %) (:first deck)) (rest (:last deck))))

(defn reread
  "Take only the sentences that survived. Give them to another reader."
  [run lib]
  (let [by-text (into {} (map (juxt :instruction identity) (vals lib)))]
    (update (:end run) :seats
            (fn [seats]
              (mapv #(or (by-text (:instruction %))
                         (throw (ex-info "The reader lacks that sentence." %))) seats)))))

(defn dismiss
  "Both were told to be polite. Offer to strike the second sentence,
   first on the left and then on the right. Keep the existing tie rule."
  [lib schedule]
  (let [bare (pair lib "")]
    (l/educate {:step 0 :seats (pair lib polite)} schedule 1
               (fn [{i :step}] {:seat i :proposal (bare i) :tie false}))))

(defn live
  "Run ./play llama q4 or ./play llama q8 in another terminal first."
  [precision instruction]
  (s/policy precision ((requiring-resolve 'ludens.llama/hear) precision instruction)))

(defn record! [precision file]
  ((requiring-resolve 'ludens.llama/record!) precision (s/sentences deck) file))

(defn repeats? [precision]
  (let [selected (mapv (:cards (read-book precision "")) [26 20 18 10 4 2])
        again (:cards (read-book precision "-repeat"))]
    (= (mapv #(s/policy precision %) selected)
       (mapv #(s/policy precision %) again))))

(defn help []
  (println "Two instructions, eight circumstances. Try the same last sentence.")
  (println "  (differ (pair q4 \"\"))              (differ (pair q4 polite))")
  (println "  (finish (pair q8 polite) 1)       (finish (pair q8 polite) 15)")
  (println "  (s/forks deck q4)                 (l/inspect (:end (school q8 :singles)))")
  (println "  (doc live)                        examples/lesson/README.md"))
