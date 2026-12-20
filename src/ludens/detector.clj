(ns ludens.detector
  (:require [ludens.text :as text]))

(defn- shares [width page]
  (let [windows (partition width 1 (re-seq text/words page))
        n (count windows)]
    (when (pos? n)
      (update-vals (frequencies windows) #(/ % n)))))

(defn- log2 [x] (/ (Math/log (double x)) (Math/log 2.0)))

(defn bits [width pages]
  (when-not (and (pos-int? width) (= 3 (count pages)) (every? string? pages))
    (throw (ex-info "Give three pages and a positive word count." {})))
  (let [parts (mapv #(shares width %) pages)]
    (if (some nil? parts)
      :too-short
      (let [total (apply merge-with + parts)
            terms (for [part parts, [passage p] part]
                    (* p (log2 (/ (* 3 p) (total passage)))))]
        (/ (reduce + terms) 3)))))

(defn readings [width rows]
  (when-not (and (= 3 (count rows)) (every? #(= 3 (count %)) rows))
    (throw (ex-info "Give three games with three books apiece." {})))
  (let [columns (apply mapv vector rows)
        detect  (partial bits width)]
    {:within (mapv detect rows)
     :across (mapv detect columns)}))
