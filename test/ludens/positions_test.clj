(ns ludens.positions-test
  (:require [clojure.edn :as edn]
            [clojure.java.io :as io]
            [clojure.string :as str]
            [clojure.test :refer [deftest is testing]]
            [ludens.agnesi :as agnesi]
            [ludens.lending :as lending]
            [ludens.lesson :as lesson]
            [ludens.order :as order]
            [ludens.save :as save]
            [ludens.table :as table]))

(defn- replay-loan [{:keys [start surveys mask]}]
  (let [[left right] (map :weights start)
        [a b] (map :start surveys)]
    (lending/hand left right (first (:wires a)) (get-in a [:settings :c])
                  (mapv #(get-in % [:settings :a]) [a b]) mask)))

(defn- check-record [file]
  (let [[kind data] (save/read-record file)]
    (case kind
      (:position :game :journey) (save/open-game file)
      :table (table/history data)
      :agnesi (agnesi/replay data)
      :lending (= data (mapv replay-loan data))
      :lesson (lesson/check data)
      ;; Reports and receipts have a checked envelope. Their experiments
      ;; own the comparisons, which can require several other files.
      (:lending-results :ferry :ferry-checks :ferry-controls :ferry-review
       :return-hearings :roundtrip :repeated :inscriptions) (some? data)
      (throw (ex-info "How do we reopen this record?" {:kind kind :file file})))))

(defn- check-example [file]
  (let [x (edn/read-string (slurp file :encoding "UTF-8"))]
    (cond
      (or (:ludens x) (:kind x)) (check-record file)
      (or (:initial x) (:commands x)) (order/history x) ; Astra's originals
      :else (some? x)))) ; plain decks and shelves

(deftest published-hands
  (doseq [file (sort (file-seq (io/file "examples")))
          :when (str/ends-with? (.getName file) ".edn")]
    (testing (str file)
      (is (check-example file)))))
