(ns ludens.table-test
  (:require [clojure.java.io :as io]
            [clojure.string :as str]
            [clojure.test :refer [deftest is testing]]
            [ludens.order :as order]
            [ludens.return :as stroke]
            [ludens.table :refer :all])
  (:import [java.nio.file Files FileAlreadyExistsException]))

(load-file "examples/return.clj")
(alias 'r 'return)

(defn private-record [x] (mapv #(mail x %) (range 6)))
(defn seventh [x] (stroke/possible-sevenths (mail x 3)))

(deftest old-hands
  (let [files (filter #(.endsWith (.getName %) ".edn")
                      (.listFiles (io/file order/folder "run")))]
    (is (= 27 (count files)))
    (doseq [file files
            :let [id (keyword (first (str/split (.getName file) #"\.")))
                  x (take-over id)]]
      (testing (name id)
        (is (= (order/history x) (history x)))
        (is (= (dissoc x :commands) (dissoc (peek (unfold x)) :commands))))))
  (is (= (mapv take-over [:ends-caught :round-caught])
         (mapv #(resume % 16) [r/ends r/round])))
  (is (= r/here (first (:short r/hands))))
  (doseq [kit (keys r/kits) x (r/hands kit)]
    (is (= (:minutes r/ends) (subvec (:minutes x) 0 6)))
    (is (= x (peek (history x))))
    (is (= (dissoc x :commands) (dissoc (peek (unfold x)) :commands)))))

(deftest between-hearing-and-entry
  (let [xs (mapv take-over [:ends-caught :round-caught])
        [a b :as held] (mapv #(then (before %1 [:hearing %2]) :call) xs [8 9])]
    (is (= (mail a 3) (mail b 3)))
    (is (= (get-in a [:desk :crossed]) (get-in b [:desk :crossed])))
    (is (= [true false] (mapv #(stroke/return-stroke? (:pending %)) held)))
    (is (= ["Take my hand." "Hold my place."]
           (mapv #(get-in % [:pending :arrivals 0 1]) held)))
    (is (= [4 4] (mapv #(get-in % [:pending :at]) held)))
    (is (thrown? clojure.lang.ExceptionInfo (before (first xs) [:hearing 10]))))
  (let [quiet (resume r/a 100)
        more (then quiet :hear)]
    (is (= "......" (page quiet)))
    (is (= :call (peek (:commands (peek (unfold more))))))
    (is (= (private-record quiet) (private-record more)))))

(deftest proposal-is-no-signature
  (let [x r/here
        held (then (before x [:hearing 8]) :call)
        again (then x :wait :close :close)
        cut-line (then x (cut :string) :close)
        no-paper (then x (cut :carbon) :lift :close)
        pencil (first (:short-pencil r/hands))]
    (is (= :armed (:catch x)))
    (is (= (:pending held) (:pending x) (:pending again) (peek (:minutes cut-line))))
    (is (= (:desk held) (:desk x) (:desk again)))
    (is (= (private-record held) (private-record x) (private-record again)))
    (is (= (mail x 4) (mail cut-line 4)))
    (is (= (mail x 3) (mail no-paper 3)))
    (is (= [1 nil] (mapv :pin [cut-line no-paper])))
    (is (= [#{0 3} #{3} #{0 3} #{3}] (mapv seventh [x cut-line no-paper pencil])))
    (is (= (:pending pencil) (:pending x)))
    (is (= :pencil (first (peek (mail pencil 3)))))
    (is (= (private-record pencil) (private-record (then pencil :close))))
    (is (= :spent (:catch cut-line)))
    (let [reset-catch (then held #(assoc % :catch :waiting) :close)]
      (is (= :spent (:catch reset-catch)))
      (is (= #{0 3} (seventh reset-catch))))
    (is (= :countersigned (first (peek (mail cut-line 3)))))
    (is (= 1 (count (filter #(= :countersigned (first %))
                            (mail (resume (then cut-line :lift) 30) 3)))))
    (is (thrown? clojure.lang.ExceptionInfo (then cut-line (cut :string))))
    (is (thrown? clojure.lang.ExceptionInfo (fit x {:carbon true})))))

(deftest a-pencil-a-carbon-and-a-string
  (let [{:keys [original carbon pencil string both loose]} r/hands
        [a b] string]
    (is (= [#{3} #{0}] (mapv seventh pencil)))
    (is (= [#{3} #{0 3}] (mapv seventh carbon) (mapv seventh both)))
    (is (= [#{0 3} #{0 3}] (mapv seventh string)))
    (is (= (mapv private-record carbon) (mapv private-record loose)))
    (is (= (mapv :desk original) (mapv :desk pencil) (mapv :desk loose)))
    (is (= (mapv :desk both) (mapv :desk string)))
    (is (= [nil 1] (mapv :pin string)))
    (is (= [:spent :spent] (mapv :catch both)))
    (is (= ".!...!" (page a) (page b)))
    (is (not= (:desk a) (:desk b)))
    (is (= (mail a 3) (mail b 3)))
    (is (= (mail a 0) (mail (first original) 0)))
    (is (= [#{3} #{0}] (mapv #(-> (mail % 1) pop peek last :possible-sevenths) string)))
    (is (every? #(= [:judgment :accept] (peek (mail % 1))) string))
    (is (= [[3 4 0] [0 3 4]] (mapv #(mapv :at (drop 6 (:minutes %))) string)))
    (is (= [21 12] (mapv #(count (:minutes (resume % 50))) string)))
    (is (= 0 (get-in (resume b 50) [:pending :at]))))
  (let [x (first (:pencil r/hands))
        poised (then (before x [:hearing 8]) :call)
        letters (mail poised 3)
        forged (assoc-in (peek letters) [1 :seventh] 0)]
    (is (= #{3} (seventh poised)))
    (is (= #{0 3} (stroke/possible-sevenths (conj (pop letters) forged))))
    (is (= #{0 3} (stroke/possible-sevenths [[:countersigned stroke/undertaking]])))
    (is (= #{0 3} (stroke/possible-sevenths [[:pencil {}]]))))
  (let [x (then (fit r/ends {:pencil true}) (tell 4 :hello))]
    (is (= [:message :hello] (peek (mail x 4))))
    (is (= #{3} (seventh (resume x 3))))))

(deftest a-move-invented-during-play
  (let [dir (Files/createTempDirectory "ludens" (make-array java.nio.file.attribute.FileAttribute 0))
        file (io/file (.toFile dir) "here.edn")
        x r/here
        y (then x (move [p] (assoc p :pin nil :pocket 1)) :close)
        z (then y (move [p] (then p #(dissoc % :pocket) (tell 3 [:receipt :scissors]))))]
    (try
      (is (= :by-hand (first (:command (last-move (then x #(assoc % :pin nil)))))))
      (is (string? (get-in y [:commands (count (:commands x)) 1 :form])))
      (is (= [3 [:receipt :scissors]] (peek (:journal z))))
      (is (= [:receipt :scissors] (peek (mail z 3))))
      (is (= (mail y 4) (mail z 4)))
      (is (= (:desk y) (:desk z)))
      (is (thrown? clojure.lang.ExceptionInfo (then x #(assoc % :journal []))))
      (is (thrown? clojure.lang.ExceptionInfo (history (assoc z :pin 1))))
      (save! file z)
      (is (= z (take-over file)))
      (is (= (unfold z) (unfold (take-over file))))
      (is (= (resume z 10) (resume (open-game file) 10)))
      (is (thrown? FileAlreadyExistsException (save! file z)))
      (spit file " 42" :append true)
      (is (thrown? clojure.lang.ExceptionInfo (open-game file)))
      (finally
        (Files/deleteIfExists (.toPath file))
        (Files/deleteIfExists dir)))))

(deftest somebody-elses-verb
  (let [visits (atom 0)
        snip (move [x] (then x (cut :string) :close))
        leave (move [x] (then x snip #(do (swap! visits inc) (assoc % :pocket :string)) :hear))
        x (then r/here leave)
        opened (unfold x)
        snipped (first (filter #(= (cut :string) (peek (:commands %))) opened))]
    (is (= :play (first (peek (:commands x)))))
    (is (= x (peek (history x))))
    (is (= 1 @visits))
    (is (= [:cut :string] (peek (:commands snipped))))
    (is (= (:pending r/here) (:pending snipped)))
    (is (= (:desk (then snipped :close)) (:desk (then r/here snip))))
    (is (= :string (:pocket (peek opened))))
    (is (= [:by-hand :call :close]
           (map #(if (vector? %) (first %) %) (take-last 3 (:commands (peek opened))))))
    (is (thrown? clojure.lang.ExceptionInfo (then x #(assoc % :commands []))))))

(deftest a-string-through-a-hand
  (let [[held held-round] (:held r/hands)
        [plain plain-round] (:short r/hands)
        [shears shears-round] (:shears r/hands)
        by-cut (then held (cut :string) :close)
        by-lift (then held :lift :close)]
    (testing "the hand feels Four's return while it is held in the latch"
      (is (= (:pending held) (:pending plain)))
      (is (= (:desk held) (:desk plain)))
      (is (= :taut (:tension held)))
      (is (= [:tug :string-tugs] (peek (mail held 3))))
      (is (= [#{3} #{0 3}] (mapv seventh [held held-round])))
      (is (= [#{0 3} #{0 3}] (mapv seventh [plain plain-round])))
      (is (= (mail held-round 3)
             (let [m (mail plain-round 3) k (inc (.indexOf m [:signed stroke/undertaking]))]
               (into (conj (subvec m 0 k) [:tether stroke/tether]) (subvec m k)))))
      (is (= (assoc (private-record held) 3 nil) (assoc (private-record plain) 3 nil))))
    (testing "a cut and a lift feel alike; only the lift is ever heard of"
      (is (= [:slack] (peek (pop (mail by-cut 3)))))
      (is (= (private-record by-cut) (private-record by-lift)))
      (let [quiet (resume by-cut 30) loud (resume by-lift 30)]
        (is (= "!....!" (page quiet)))
        (is (= "......" (page loud)))
        (is (every? (fn [i] (= (mail quiet i) (subvec (mail loud i) 0 (count (mail quiet i))))) (range 6)))))
    (testing "his own scissors"
      (is (= [[:tug :string-tugs] [:cut :string]] (take-last 2 (mail shears 3))))
      (is (= (:pending shears) (:pending held)))
      (is (not (contains? (:kit shears) :string)))
      (is (= [:countersigned stroke/undertaking] (peek (mail (then shears :close) 3))))
      (is (= (assoc (private-record (resume (then shears :close) 30)) 3 nil)
             (assoc (private-record (resume by-cut 30)) 3 nil)))
      (is (= #{0 3} (seventh shears-round))))
    (testing "the term, the slack and the fitting"
      (is (= #{0 3} (seventh (then plain (tell 3 [:tug :string-tugs])))))
      (is (= [#{0 3} #{0 3}] (mapv seventh (mapv #(r/deal % {:string :loose :hand 3}) [r/ends r/round]))))
      (is (= [#{3} #{0 3}] (mapv seventh (mapv #(r/deal % {:string :working :hand 3}) [r/ends r/round]))))
      (is (= #{3} (stroke/possible-sevenths (mail (r/deal r/ends {:string :short :hand 1}) 1))))
      (is (thrown? clojure.lang.ExceptionInfo (fit r/ends {:hand 3})))
      (is (thrown? clojure.lang.ExceptionInfo (fit r/ends {:string :short :shears true})))
      (is (thrown? clojure.lang.ExceptionInfo (fit r/ends {:string :short :hand 6})))
      (is (thrown? clojure.lang.ExceptionInfo (then held (cut :hand)))))))

(deftest strokes-in-flight
  (let [[x other] (:pair r/hands)
        waiting (then x :close)
        first-in (then x (contact 5))
        both (then first-in (contact 3))]
    (is (= #{3 5} (:strokes x) (:strokes waiting)))
    (is (= (private-record x) (private-record waiting)))
    (is (nil? (:strokes other)))
    (is (= #{3} (:strokes first-in)))
    (is (nil? (:strokes both)))
    (is (nil? (get-in both [:kit :string])))
    (is (= (:pending x) (:pending both) (peek (:minutes (then both :close)))))
    (is (= (:desk x) (:desk both)))
    (is (= (private-record first-in) (private-record both)))
    (is (= both (peek (history both))))
    (is (thrown? clojure.lang.ExceptionInfo (then other (contact 3))))
    (is (thrown? clojure.lang.ExceptionInfo (then first-in (contact 5))))
    (is (thrown? clojure.lang.ExceptionInfo (then x (contact 2))))
    (is (thrown? clojure.lang.ExceptionInfo (fit r/ends {:scissors #{3}})))
    (is (thrown? clojure.lang.ExceptionInfo (fit r/ends {:string :short :scissors #{6}})))
    (is (thrown? clojure.lang.ExceptionInfo (fit r/ends {:string :short :receipt true}))))
  (doseq [i (range 6)]
    (let [kit {:string :short :scissors #{i} :receipt true}
          x (r/deal r/ends kit)
          swing (contact i)
          made (then x swing)
          missed (then x :lift swing)]
      (is (= [[:tug :string-tugs] [:squeeze]] (take-last 2 (mail x i))))
      (is (= [[:slack] [:cut :string]] (take-last 2 (mail made i))))
      (is (= [:slack] (peek (mail missed i))))
      (is (= :short (get-in missed [:kit :string])))
      (is (nil? (:strokes (r/deal r/ends (assoc kit :string :loose))))))))
