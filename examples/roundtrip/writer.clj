(ns roundtrip)

(defn scene [seat cue] (deal :lend seat cue))
(def here (scene 55 [4 1]))
(def other (scene 0 [1 1]))

(defn written [start rule]
  (let [local (then start :local)]
    (then (if (string? rule) (r/inscribe local rule) (r/write-sign local rule)) :ask)))

(def replies (vec (for [n (range 16)]
                    (apply str (for [i [3 2 1 0]] (if (bit-test n i) 1 0))))))

(defn- requests []
  (for [[start rules]
        (concat (for [{:keys [seat cue status]} (survey :lend outward) :when (= status :matched)]
                  [(scene seat cue) [:same :opposite]])
                [[here replies]])
        rule rules]
    (r/request (written start rule) :ask)))

(defn record-writing! [path]
  (let [ks (vec (distinct (remove @archive (requests))))]
    (save/write-record! path :inscriptions
                        (mapv (fn [k] [k (r/live k)]) ks))))

(def inscriptions
  (delay
    (let [[kind entries] (save/read-record (str directory "writing.edn"))]
      (when-not (and (= kind :inscriptions)
                     (= (distinct (remove @archive (requests))) (map first entries))
                     (every? #(lesson/receipt? :q4 (second %)) entries))
        (throw (ex-info "Check the written histories against the original journeys." {})))
      (into @archive entries))))

(defn answer [start rule]
  (r/step @inscriptions (written start rule) :ask))

(defn writings []
  (for [{:keys [seat cue status]} (survey :lend outward) :when (= status :matched)
        :let [start (scene seat cue)
              [asked local] (mapv finish (pair start))
              same (answer start :same)
              opposite (answer start :opposite)]]
    {:seat seat :cue cue :changed (not= (:signal asked) (:signal local))
     :same (= (:signal asked) (:signal same))
     :opposite (= (:signal asked) (:signal opposite))
     :sensitive (not= (:signal same) (:signal opposite))
     :same-four (= (digits asked) (get-in (peek (:log same)) [:receipt :bits]))
     :home (:home same)}))

(defn writing-count []
  (into {} (for [[different rows] (group-by :changed (writings))]
             [(if different :different :equal)
              (assoc (into {} (for [k [:same :opposite :sensitive :same-four :home]]
                                [k (count (filter k rows))]))
                     :hands (count rows))])))
