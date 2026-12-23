(ns ludens.text
  (:require [clojure.string :as str])
  (:import [java.text Normalizer Normalizer$Form]
           [java.util Locale]))

(def words #"[\p{L}\p{N}]+(?:[’'-][\p{L}\p{N}]+)*")
(def letters #"[\p{L}\p{Nl}\p{No}]+")

(defn paragraphs [s]
  (->> (str/split s #"(?U)\n\s*\n")
       (mapv #(str/join " " (re-seq #"(?U)\S+" %)))
       (remove empty?)
       vec))

(defn cut [pattern s] (vec (re-seq pattern s)))

(defn nfc [s] (Normalizer/normalize s Normalizer$Form/NFC))
(defn cue-words [s] (cut words (.toLowerCase (nfc s) Locale/ROOT)))

(defn places
  "Compare zero-based places for substitution, book exchanges and concordance gaps."
  [^String s]
  {:substitute (cut letters s) :book (cut words s) :gap (cue-words s)
   :code-points (mapv #(format "U+%04X" %) (.toArray (.codePoints s)))
   :nfc (nfc s)})

(defn clauses [s]
  (str/split (str/replace s #"\r\n?" "\n") #"[.!?;:,…]|\n\h*\n"))

(defn render [pattern s row]
  (let [gaps (str/split s pattern -1)]
    (when-not (= (count gaps) (inc (count row)))
      (throw (ex-info "Lost a place on the page." {})))
    (str (apply str (interleave gaps row)) (peek gaps))))

;; Count letters as Unicode code points. A reader hears all UTF-8 bytes
;; of a letter before it can raise its hand.
(defn characters [s] (re-seq #"(?s)." s))
(defn length [^String s] (.codePointCount s 0 (.length s)))
(defn split-end [^String s n]
  (let [at (.offsetByCodePoints s (.length s) (- (min n (length s))))]
    [(subs s 0 at) (subs s at)]))
(defn tail [s n] (second (split-end s n)))

(defn precedes? [^String a ^String b]
  (loop [i 0]
    (cond
      (= i (.length b)) false
      (= i (.length a)) true
      :else (let [x (.codePointAt a i), y (.codePointAt b i)]
              (if (= x y)
                (recur (+ i (Character/charCount x)))
                (< x y))))))
