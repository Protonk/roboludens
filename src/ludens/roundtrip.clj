(ns ludens.roundtrip
  "Private conversations, with one sign passed between appointments."
  (:require [ludens.agnesi :as a]
            [ludens.ferry :as f]
            [ludens.lending :as lending]
            [ludens.lesson :as lesson]
            [ludens.envelope :as save]))

;; A request is a complete replay key. Histories are values carried by
;; the clerk, never persistent state in either inference server.
(defn live [[reader history instruction question]]
  ((requiring-resolve 'ludens.llama/read-four)
   reader (lesson/prompt history instruction question)))

(defn questions
  "The two possible return questions for each completed first turn."
  [book]
  (for [{:keys [instruction receipts]} (:cards (lesson/check book))
        [q r] (map vector lending/questions receipts)
        feedback [1 -1]]
    [(:reader book) [[instruction q (:bits r)]] instruction (assoc q 1 feedback)]))

(defn record! [book file]
  (let [entries (mapv (fn [k] [k (live k)]) (questions book))]
    (save/write-record! file :return-hearings
                        {:format lesson/format-v1 :entries entries})))

(defn openings [book]
  (into {} (for [{:keys [instruction receipts]} (:cards (lesson/check book))
                 [q r] (map vector lending/questions receipts)]
             [[(:reader book) [] instruction q] r])))

(defn readings
  "Check the return questions against the actual opening answers."
  [book file]
  (let [[kind {:keys [format entries]}] (save/read-record file)]
    (when-not (and (= :return-hearings kind) (= lesson/format-v1 format)
                   (= (vec (questions book)) (mapv first entries))
                   (every? #(lesson/receipt? (:reader book) (second %)) entries))
      (throw (ex-info "The hearings do not belong to this opening." {:file file})))
    (into (openings book) entries)))

(defn begin
  "Use two different readers. Each keeps only its own completed turns.
   Supply #{} to start a game with no retention."
  [readers instruction cue rack retain]
  (when-not (and (= 2 (count readers)) (= 2 (count (set readers)))
                 (contains? f/inputs cue) (set? retain)
                 (every? (set readers) retain) (every? f/codes rack))
    (throw (ex-info "Check the readers, cue, rack and memory rule." {:cue cue})))
  {:readers readers :instruction instruction :cue cue :rack rack :retain retain
   :at 0 :history {} :wires [9 0 0] :log []
   :bill {:calls 0 :prompt 0 :generated 0 :signals 0 :held 0 :moved 0
          :rent (count rack) :units (count rack)}})

(defn- size-of [turns]
  (if (seq turns) (alength (.getBytes ^String (lesson/transcript turns) "UTF-8")) 0))

(defn- turn [wires i sign]
  (let [j (mod (inc i) 3)
        [a b] (a/hinge :nearest (* 4 sign) [(wires i) (wires j)])]
    (assoc wires i a j b)))

(defn- chosen [receipt index]
  (if (= \0 (nth (:bits receipt) (- 3 index))) 1 -1))

(defn request
  "The next reader's complete input, including only its own transcript."
  [{:keys [readers at history instruction cue signal]} move]
  (let [reader (nth readers (mod at 2))
        x (lending/questions (first cue))
        question (case at
                   0 x
                   1 (assoc x 2 (if (= :flip move) (- signal) signal))
                   2 (assoc x 1 signal))]
    [reader (get history reader []) instruction question]))

(defn step
  "Advance one appointment. :ask consults the scheduled reader. At the
   first stop :local skips it and :mute retains a hearing but delivers the
   local answer. At the second :wire passes the sign unchanged and :flip
   reverses the incoming sign before asking. The last stop always asks."
  [hear {:keys [at instruction cue rack retain history signal wires] :as here} move]
  (when-not (and (< at 3) (([#{:ask :local :mute} #{:ask :wire :flip} #{:ask}] at) move))
    (throw (ex-info "That move is unavailable." {:at at :move move})))
  (let [[_ index] cue
        [reader prior _ question :as key] (request here move)
        local (when (#{:local :mute} move)
                (or (f/local rack (f/inputs cue))
                    (throw (ex-info "No gate fires." {:cue cue :rack rack}))))
        receipt (when (#{:ask :mute :flip} move)
                  (or (hear key) (throw (ex-info "This hearing is missing." {:key key}))))
        sign (cond local (:act local) (= move :wire) signal :else (chosen receipt index))
        next-wires (turn wires at sign)
        histories (if (and receipt (retain reader))
                    (assoc history reader (conj prior [instruction question (:bits receipt)]))
                    history)
        send (if (< at 2) 1 0)
        store (if (< at 2) (reduce + (map size-of (vals histories))) 0)
        cost {:calls (if receipt 1 0) :prompt (or (:tokens receipt) 0)
              :generated (count (:logp receipt)) :signals send :held store
              :units (+ send (if receipt 2 0))}
        arrival {:at (inc at) :move move :reader reader :question (when receipt question)
                 :input signal :part (:part local) :receipt receipt :delivered sign
                 :wires next-wires :cost cost}]
    (-> here
        (assoc :at (inc at) :signal sign :history histories :wires next-wires)
        (update :log conj arrival)
        (update :bill #(merge-with + % cost))
        (cond-> (= at 2) (assoc :home (= [9 0 0] next-wires))))))

(defn- replace-memory [here reader turns move]
  (let [moved (size-of turns)]
    (-> here
        (update :history #(if (seq turns) (assoc % reader turns) (dissoc % reader)))
        (update-in [:bill :moved] + moved)
        (update :log conj {:after (:at here) :move move :reader reader
                           :received turns :bytes moved}))))

(defn forget [here reader] (replace-memory here reader [] :forget))

(defn exchange
  "Swap just one reader's text at the same boundary. The physical
   positions, other reader's history and bills stay with their travellers."
  [left right reader]
  (when-not (and (= (:at left) (:at right) 2)
                 (= (:readers left) (:readers right))
                 (some #{reader} (:readers left)))
    (throw (ex-info "Exchange between the second and third appointments." {})))
  (mapv (fn [a b] (replace-memory a reader (get-in b [:history reader] []) :exchange))
        [left right] [right left]))

(defn play [hear start moves] (reduce (partial step hear) start moves))

(defn page [here] (into [] (keep :delivered) (:log here)))

(defn inscribe
  "After a local opening, supply an explicit four-digit turn to the
   first reader. The clerk logs its provenance and the whole text."
  [{:keys [at readers cue retain instruction log] :as here} bits]
  (let [reader (first readers)]
    (when-not (and (= at 1) (= :local (:move (peek log))) (retain reader)
                   (string? bits) (re-matches #"[01]{4}" bits))
      (throw (ex-info "Write once, immediately after a local opening." {:bits bits})))
    (let [turns [[instruction (lending/questions (first cue)) bits]]
          cost {:held (size-of turns) :units 1}]
      (-> here
          (assoc-in [:history reader] turns)
          (update :log conj {:after at :move :inscribe :reader reader
                             :received turns :cost cost})
          (update :bill #(merge-with + % cost))))))

(defn write-sign
  "Keep just the addressed sign, or its opposite. Fill the rest forward."
  [{:keys [cue signal] :as here} rule]
  (let [sent (case rule :same signal :opposite (- signal))]
    (inscribe here (apply str (assoc (vec "0000") (- 3 (second cue)) (if (pos? sent) \0 \1))))))
