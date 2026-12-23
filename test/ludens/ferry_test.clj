(ns ludens.ferry-test
  (:require [clojure.test :refer [deftest is]]
            [ludens.envelope :as save]
            [ludens.ferry :as f]))

(load-file "examples/ferry.clj")
(alias 'e 'ferry)

(deftest a-fixed-envelope
  (is (= [] (f/unpack (f/pack []))))
  (is (= 132 (count f/codes)))
  (is (every? #(= [%] (f/unpack (f/pack [% [0 1]]))) f/parts))
  (is (= 32 (count (set (vals f/inputs)))))
  (doseq [seat (range 4)
          :let [{:keys [fit exam]} (f/split seat)]]
    (is (= [24 8] (mapv count [fit exam])))
    (is (= (set f/cues) (set (concat fit exam))))
    (is (every?
         (fn [offer]
           (let [batch (map #(f/supplies fit :lend offer %) (range 24))]
             (and (= 12 (count (filter #(= :lend (:relief (second %))) batch)))
                  (= (set fit) (set (map ffirst batch)) (set (map (comp second first) batch))))))
         e/offers))))

(deftest meter
  (let [calls (atom [])
        world {:wind (constantly -1)
               :line (fn [cue] (swap! calls conj cue) {:bit -1 :tokens 71})}
        route [[1 1] [5 1]]
        terms {:price 40 :relief :lend}
        fly #(f/sail world % route terms)
        a (fly [])]
    (is (= [[1 1]] @calls))
    (is (= [-41 41 71 false] ((juxt :net :bill :tokens :home) a)))
    (is (= [9 -25] (e/page a)))
    (let [b (fly [[-2 -6]])]
      (is (= route @calls))
      (is (= [58 42 71 true] ((juxt :net :bill :tokens :home) b)))
      (is (= [9 25] (e/page b))))
    (is (:home (fly [[0 -6]])))
    (is (false? (:home (f/sail world [] route (assoc terms :price nil)))))
    (is (= route @calls))
    (is (= [25 0] (get-in (f/sail (assoc world :fallback -1) [] route
                                   (assoc terms :price nil)) [:far :back])))
    (is (= route @calls))))

(deftest only-the-parcel-and-balance
  (let [[a b] (e/sixteen 2)
        far [5 1]
        swap-in #(e/land (assoc a :parcel (:parcel %)) far)]
    (is (= [92 27] (mapv :parcel [a b])))
    (is (= 2 (:balance a) (:balance b)))
    (is (= [9 -25] (e/page (swap-in a))))
    (is (= [9 25] (e/page (swap-in b))))
    (is (= (:far (swap-in b)) (:far (e/land b far))
           (:far (e/land (assoc a :parcel 0) far))))
    (is (every? #(= [9 -25] (e/page (e/land % far))) (e/sixteen nil)))
    (is (e/like-blank? (:pilot a)))
    (is (not (e/like-blank? (:pilot a) {:fallback -1})))
    (is (e/like-blank? [[0 -6]] {:fallback -1}))
    (is (not (e/like-blank? (:pilot b))))
    (let [here (first (e/sixteen nil))]
      (is (every? #(= (e/page (e/land here %)) (e/page (e/land (assoc here :parcel 0) %)))
                  f/cues)))))

(deftest whole-journeys-only
  (let [run (e/raise :private 16)
        edit (nth (:log run) 183)]
    (is (= [(e/pilot :private 16) 16 18 8]
           [(:end edit) (get-in edit [:incumbent :home])
            (get-in edit [:challenger :home]) (:fee edit)]))
    (is (nil? (get-in edit [:offer :price])))
    (is (= (:end run)
           (:end (f/educate (e/original 16) 16 :private
                            (subvec e/offers 144) (f/position run 144)))))
    (is (every? #(= (:accepted %)
                    (> (- (get-in % [:challenger :net]) (:fee %))
                       (get-in % [:incumbent :net])))
                (:log run)))))

(deftest an-unasked-question
  (let [[a b :as two] (e/polite)]
    (is (= (get-in a [:joined :pilot]) (get-in b [:joined :pilot])))
    (is (= [[9 25] [9 25]] (mapv (comp e/page :joined) two)))
    (is (= [[9 -25] [-9 -25]] (mapv (comp e/page :forced) two)))
    (is (= [0 [[1 1] [5 1]]] (first (e/replacements :lend))))
    (is (= 61 (count (e/replacements :lend))))
    (is (= 34 (count (e/replacements :lend-cut)))))
  (let [hand (first (e/hands [(e/original 0)] [(e/pilot :lend 0)]))
        trap (assoc hand :route [[1 1] [5 1]] :events #{:far-repaired}
                    :trips (e/routes (e/original 0) (e/pilot :lend 0) [[1 1] [5 1]]))]
    (with-redefs [e/hands (fn [_ _] [(assoc-in trap [:trips :joined :far :act] 1)])]
      (is (empty? (e/replacements :lend))))))

(deftest the-archive
  (is (= 64 (count e/original)))
  (is (= 16 (count e/amended)))
  (is (e/verify))
  (doseq [[_ r] (e/scores)]
    (is (= (:joined r) (+ (:cut r) (:near-repairs r) (:far-repairs r)
                           (- (:near-spoils r)) (- (:far-spoils r)))))
    (is (<= (+ (:near r) (:far r)) (:trips r)))))

(deftest a-second-hearing-of-the-first-cue
  (let [rooms (mapv :joined (e/polite [1 1]))]
    (is (apply = (map #(select-keys % [:near :pilot :balance :parcel :bill]) rooms)))
    (is (= [-1 1] (mapv #(get-in % [:far :call :bit]) rooms)))
    (is (= [[9 25] [9 -25]] (mapv e/page rooms)))
    (is (= [5 5] (mapv :bill rooms))))
  (let [worlds [(e/original 0) (e/original 16)]
        routes (f/pairs (:exam (f/split 0)))
        apart (fn [readout]
                (count (filter (fn [route]
                                 (let [play #(f/sail % (e/pilot :lend 0) route
                                                      {:relief :lend :price 2})]
                                   (apply not= (map (comp readout play) worlds)))) routes)))]
    (is (= 40 (apart e/page)))
    (is (= 16 (apart #(get-in % [:far :call :bit]))))))

(deftest the-fitting-and-the-examination
  (let [rack (e/pilot :private 16)
        bare (vec (rest rack))
        score (fn [r price]
                (count (filter :home
                               (for [pair (f/pairs (:exam (f/split 16)))]
                                 (f/sail (e/original 16) r pair {:price price})))))]
    (is (= [25 36] (mapv #(score % nil) [rack bare])))
    (is (= [16 26] (mapv #(score % 2) [rack bare]))))
  (let [distinct-parts #(count (set (map :part (remove (comp #{:prune} :op) %))))]
    (is (= 121 (distinct-parts (take 132 e/offers))))
    (is (= 126 (distinct-parts e/offers)))
    (is (= [:prune [2 2]] ((juxt :op :part) (e/offers 35))))
    (is (= 8 (count (filter #(zero? (:shift %)) e/offers))))))

(deftest the-right-to-ask
  (let [world (e/original 0)
        terms {:relief :lend :price 2 :first-call :near-only}
        sail #(f/sail world % [[1 1] [5 1]] terms)
        miss (sail [])
        hit (sail (e/pilot :lend 0))]
    (is (get-in miss [:near :call]))
    (is (nil? (get-in miss [:far :call])))
    (is (nil? (get-in hit [:near :call])))
    (is (nil? (get-in hit [:far :call])))
    (is (nil? (:balance hit)))
    (is (= [9 -25] (e/page hit)))))

(deftest select-before-either-cue
  (let [rack (e/pilot :private 16)
        result (e/choose 16 rack)
        send (:send result)
        terms {:relief :lend :send send :price nil}]
    (is (= [92 0 16 32] (f/letters rack)))
    (is (= [13 13 14 13] (mapv :home (:trials result))))
    (is (= [16 96 24 408] ((juxt :send :journeys :fee :bill) result)))
    (is (= [9 25] (e/page (f/sail (e/original 16) rack [[1 1] [5 1]] terms))))
    (is (thrown? clojure.lang.ExceptionInfo
                 (f/depart (e/original 16) rack [1 1] (assoc terms :send 27))))
    (is (= [0] (f/letters [])))
    (is (= [92 0] (f/letters [[2 2] [2 2]]))))
  (let [result (e/review :private)]
    (is (= result (get-in (second (save/read-record "examples/ferry/review.edn"))
                          [0 :private])))
    (is (= [2764 2648 2808 2566]
           (mapv #(get-in result [:rights % :home]) [:ordinary :near-only :reserve :force])))
    (is (= [4512 15968 16]
           ((juxt :journeys :bill :changed) (get-in result [:choice [:trial nil]]))))))
