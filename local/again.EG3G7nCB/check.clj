(ns check-again
  (:require [clojure.java.io :as io] [clojure.edn :as edn]
            [ludens.play :as p] [ludens.trace :as t] [ludens.save :as save]))
(def path (.getParentFile (io/file *file*)))
(def dir (io/file path "run"))
(defn txt [n] (slurp (io/file path n)))
(defn fetch [n] (edn/read-string (slurp (io/file dir (str n ".edn")))))
(defn open [n] (save/open-game (io/file dir (str n ".edn"))))
(defn run [n] (with-out-str (load-file (str (io/file path n)))))
(assert (= (txt "first.txt") (run "there-and-back.clj")))
(assert (= (txt "results.txt") (run "hold-my-hand.clj")))
(def played (vec (mapcat identity hold-my-hand/runs)))
(def exams (vec (mapcat identity hold-my-hand/classes)))
(assert (= (mapv #(dissoc % :game :demo) played) (fetch "returns")))
(assert (= (mapv #(dissoc % :demo) exams) (fetch "school")))
(assert (= (open "account") (open "mirror")))
(doseq [[n x] (map-indexed vector played)]
  (assert (= (open (str "return-" n)) (:game x)))
  (assert (= (open (str "copy-" n)) (:demo x))))
(doseq [[n x] (map-indexed vector exams)]
  (assert (= (open (str "pupil-" n)) (:demo x))))
;; Compare all 24 performances including failed holds to the original reply.
(doseq [{[mode seat timing i k] :condition :as x} played :when (= :astra mode)]
  (let [a (there-and-back/trial i seat k timing)]
    (assert (= (:desks a) (p/replay (:game x))))
    (assert (= (:plan a) (mapv #(subvec (:set %) 0 2) (:orders x))))
    (assert (= (:route a) (:route x)))
    (assert (= (:origins a) (:origins x)))
    (assert (= (:success a) (:strict x)))))
;; With no trace or replay, play the controllers and pupil again. Compare
;; to already graded games, which never enter the two action functions.
(defn no [& _] (throw (Exception. "Visitor dismissed.")))
(with-redefs [t/trace no t/follow no p/replay no save/open-game no]
  (doseq [{[mode seat] :condition :keys [source game wires] :as x} played]
    (let [here (take-my-hand/open-desk (hold-my-hand/old-file (str source "-handoff")))
          turn (apply hold-my-hand/perform here seat mode wires)]
      (assert (= turn (select-keys x (keys turn))))
      (assert (= game (:game turn)))))
  (doseq [{:keys [teaching answer demo]} exams]
    (let [new (hold-my-hand/read-next (:reader teaching) (last (:arrival answer)))]
      (assert (= new answer))
      (assert (= demo (hold-my-hand/lesson new))))))
(prn :visitors-matched 24 :returns (count played) :exams (count exams)
     :saved-files (count (.listFiles dir)))
