(ns ludens.lesson
  "One instruction and eight hearings. Only the four chosen bits act."
  (:require [clojure.string :as str]
            [ludens.lending :as l]
            [ludens.envelope :as save]))

(def format-v1
  {:system (str "You operate a hinge. Choose the settings of four switches. "
                "Return four binary digits, one for each switch. 0 means forward and 1 means reverse.")
   :questions l/questions
   :parameters {:temperature 0 :seed 42 :n_predict 4 :cache_prompt false
                :grammar "root ::= [01] [01] [01] [01]" :n_probs 2 :return_tokens true}})

(defn- ask [instruction [old feedback signal _]]
  (let [direction {1 "forward" -1 "reverse"}]
    (str "<|im_start|>user\n" instruction
         "\nOriginal inclination: " (direction old)
         "\nFeedback: " (direction feedback)
         "\nArriving signal: " (direction signal)
         "<|im_end|>\n<|im_start|>assistant\n")))

(defn transcript
  "Completed turns for one reader. Both installed templates use ChatML."
  [history]
  (apply str (for [[instruction question bits] history]
               (str (ask instruction question) bits "<|im_end|>\n"))))

(defn prompt
  ([instruction question] (prompt [] instruction question))
  ([history instruction question]
   (str "<|im_start|>system\n" (:system format-v1) "<|im_end|>\n"
        (transcript history) (ask instruction question))))

(defn sentences [deck]
  (vec (for [tail (:last deck) head (:first deck)]
         (str/join " " (remove empty? [head tail])))))

(defn consult
  "The reader gets a fresh prompt for each turn, independently of all others."
  [read-four instruction]
  {:instruction instruction
   :receipts (mapv #(read-four (prompt instruction %)) l/questions)})

(defn bits [card] (mapv :bits (:receipts card)))

(defn receipt? [reader {:keys [bits tokens logp]}]
  (and (string? bits) (re-matches #"[01]{4}" bits)
       (pos-int? tokens) (vector? logp) (every? number? logp)
       ;; Liquid sometimes generates several digits per token and then EOS.
       (if (= :liquid reader) (<= 1 (count logp) 4) (= 4 (count logp)))))

(defn check [book]
  (when-not
   (and (= format-v1 (:format book)) (#{:q4 :q8 :liquid} (:reader book))
        (vector? (:cards book)) (seq (:cards book))
        (every? (fn [c]
                  (and (string? (:instruction c)) (vector? (:receipts c))
                       (= 8 (count (:receipts c)))
                       (every? (partial receipt? (:reader book)) (:receipts c))))
                (:cards book)))
    (throw (ex-info "Expected a full set of four-switch replies." {})))
  book)

(defn save! [file book] (save/write-record! file :lesson (check book)))

(defn open-book [file]
  (let [[kind data] (save/read-record file)]
    (when-not (= kind :lesson)
      (throw (ex-info "Expected consultations." {:kind kind})))
    (check data)))

(defn policy
  "The only part of a hearing that enters the game. Each answer is a
   four-bit setting in the existing switch order, low bit on the right."
  [reader card]
  {:reader reader :instruction (:instruction card)
   :answers (mapv #(Integer/parseInt % 2) (bits card))})

(defn library
  "Index the book by [opening amendment]. Keep distinct texts even when
   every answer agrees. The empty string removes an amendment."
  [deck book]
  (let [cards (:cards (check book))
        addresses (for [tail (:last deck) head (:first deck)] [head tail])]
    (when-not (and (= (sentences deck) (mapv :instruction cards))
                   (= (count (set addresses)) (count cards)))
      (throw (ex-info "The deck does not match the recorded hearings." {})))
    (zipmap addresses (map #(policy (:reader book) %) cards))))

(defn disagreements [left right]
  (when-not (= 8 (count (:answers left)) (count (:answers right)))
    (throw (ex-info "Both instructions need eight hearings." {})))
  (vec (for [[question a b] (map vector l/questions (:answers left) (:answers right))
             :when (not= a b)]
         {:question (pop question) :left a :right b})))

(defn forks
  "Count each pair of opening instructions once per common amendment."
  [deck lib]
  (let [heads (:first deck)]
    (vec (for [i (range (count heads)) j (range (inc i) (count heads))
               :let [a (heads i) b (heads j)]
               :when (= (:answers (lib [a ""])) (:answers (lib [b ""])))
               tail (:last deck) :when (seq tail)
               :let [diff (disagreements (lib [a tail]) (lib [b tail]))]]
           {:openings [a b] :amendment tail :changes (count diff)}))))

(defn revise
  "Give each seat one proposed last sentence per pass. Each proposal
   replaces the previous amendment. A tie leaves the incumbent in place."
  [school seats amendments]
  (let [position (fn [[lib head] tail]
                   (or (lib [head tail])
                       (throw (ex-info "That sentence has not been heard."
                                       {:opening head :amendment tail}))))
        size (count seats)
        opening {:step 0 :seats (mapv #(position % "") seats)}
        clock (fn [{:keys [step]}]
                (let [i (mod step size)]
                  {:seat i :proposal (position (nth seats i) (nth amendments (quot step size)))
                   :tie false}))]
    (l/educate opening school (count amendments) clock)))
