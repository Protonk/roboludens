(ns ludens.trace
  (:require [ludens.exchange :as exchange]
            [ludens.play :as play]
            [ludens.text :as text]))

(defn- addresses [books]
  (mapv (fn [b paragraphs]
          (mapv (fn [p s] (mapv #(vector b p %) (range (count (text/cut text/words s)))))
                (range) paragraphs))
        (range) books))

(defn- transport [books {:keys [paragraph move order]}]
  (cond
    move (let [rows (mapv #(% paragraph) books)]
           (mapv #(assoc %1 paragraph %2) books (exchange/rotate-rows rows move)))
    (exchange/swaps? order) (update-in books [(:book order) paragraph]
                                       exchange/swap-neighbors (:place order))
    :else books))

(defn trace
  "Follow copies from [book paragraph place] in the first game. A continuation
  can change readers at the boundary. A rewrite of the books starts a new trace."
  [game & continuations]
  (let [games (cons game continuations)
        histories (mapv play/replay games)
        start (:start game)
        history (cons start (mapcat rest histories))
        origins (reductions #(reduce transport %1 (:events %2))
                            (addresses (:books start)) (mapcat :log games))]
    (doseq [[left right] (partition 2 1 games)
            :let [{:keys [before changes]} (:intervention right)]]
      (when-not (and (= (:end left) (or before (:start right)))
                     (= (get-in left [:end :number]) (get-in right [:start :number]))
                     (not-any? #(= :books (ffirst %)) changes))
        (throw (ex-info "Continue from the previous position with the same copies."
                        {:stage (get-in left [:end :number])}))))
    (mapv #(assoc (select-keys %1 [:number :books]) :origins %2) history origins)))

(defn follow
  "Find one starting word at every stage, including stages where the page stayed put."
  [frames [b p k :as origin]]
  (when-not (and (vector? origin) (= 3 (count origin)) (every? nat-int? [b p k])
                 (= origin (get-in (:origins (first frames)) origin)))
    (throw (ex-info "Choose a starting book, paragraph and word." {:origin origin})))
  (mapv (fn [{:keys [number origins]}]
          [number (first (for [book (range 3)
                               :let [place (.indexOf ^java.util.List (get-in origins [book p]) origin)]
                               :when (<= 0 place)]
                           [book p place]))])
        frames))

(defn- places [page strip]
  (let [rows (map #(text/cut text/words %) (text/clauses page))]
    (for [[offset row] (map vector (reductions + 0 (map count rows)) rows)
          [k window] (map-indexed vector (partition (count strip) 1 row))
          :when (= strip window)]
      (+ offset k))))

(defn appearances
  "Find exact words within a single clause and report where each one started."
  [frames phrase]
  (let [strip (text/cut text/words phrase)]
    (when (empty? strip)
      (throw (ex-info "Choose at least one word." {})))
    (for [{:keys [number books origins]} frames
          [b book] (map-indexed vector books)
          [p page] (map-indexed vector book)
          k (places page strip)]
      {:stage number :at [b p k]
       :origins (subvec (get-in origins [b p]) k (+ k (count strip)))})))
