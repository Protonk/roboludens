(ns ludens.roundtrip-test
  (:require [clojure.test :refer [deftest is]]
            [ludens.lesson :as lesson]
            [ludens.roundtrip :as r]))

(load-file "examples/roundtrip.clj")
(alias 'e 'roundtrip)

(deftest conversations
  (let [q [1 -1 1 1]
        opening (lesson/prompt "First" q)
        follow (lesson/prompt "Second" q)
        turn (subs follow (.indexOf follow "<|im_start|>user"))]
    (is (= (str opening "0101<|im_end|>\n" turn)
           (lesson/prompt [["First" q "0101"]] "Second" q))))
  (let [compressed {:bits "0000" :tokens 71 :logp [-1 -2 -3]}]
    (is (lesson/receipt? :liquid compressed))
    (is (not (lesson/receipt? :q4 compressed)))
    (is (not (lesson/receipt? :liquid (assoc compressed :bits "000")))))
  (is (= 3072 (count @e/archive)))
  (is (= 21 (count (e/repeats @e/archive))))
  (is (e/check-repeats)))

(deftest two-identical-pages
  (let [[a b] (e/pair e/here)
        [a' b'] (r/exchange a b :q4)
        run #(mapv (comp :wires e/finish) %)
        first-home [[9 0 0] [-9 0 0]]]
    (is (= [-1 -1] (r/page a) (r/page b)))
    (is (= [0 0 9] (:wires a) (:wires b)))
    (is (= (get-in a [:history :liquid]) (get-in b [:history :liquid])))
    (is (nil? (get-in b [:history :q4])))
    (is (= first-home (run [a b])))
    (is (= (vec (reverse first-home)) (run [a' b'])))
    (is (= first-home (run (r/exchange a b :liquid))))
    (is (= [207 0] (mapv #(get-in % [:bill :moved]) [b' a'])))
    (is (= (r/request b :ask) (r/request (r/forget a :q4) :ask)))
    (is (= (:history a) (:history (e/then e/here :mute :ask))))
    (is (= [9 7] (mapv #(get-in (e/finish %) [:bill :units]) [a b])))
    (is (= [3 2] (mapv #(get-in (e/finish %) [:bill :calls]) [a b])))
    (is (= [621 207] (mapv #(get-in % [:bill :held]) [a b])))
    (is (= [[9 0 0] [9 0 0]] (run (e/pair e/here :flip))))
    (is (= [[-9 0 0] [-9 0 0]] (run (e/pair (assoc e/here :retain #{})))))
    (is (= [[-9 0 0] [-9 0 0]] (run (e/pair e/other :wire))))
    (is (thrown? clojure.lang.ExceptionInfo (r/exchange e/here b :q4)))
    (is (thrown? clojure.lang.ExceptionInfo (e/then (e/finish a) :ask)))))

(deftest only-the-scheduled-requests
  (let [calls (atom [])
        hear (fn [k] (swap! calls conj k) (@e/archive k))
        start (assoc e/here :retain #{:q4})
        end (r/play hear start [:local :ask :ask])]
    (is (= [:liquid :q4] (mapv first @calls)))
    (is (every? empty? (map second @calls)))
    (is (= #{:q4} (set (keys (:history end)))))
    (is (= 0 (get-in end [:bill :held])))
    (is (thrown? clojure.lang.ExceptionInfo (r/step {} e/here :ask)))
    (is (thrown? clojure.lang.ExceptionInfo (r/step hear (assoc start :rack []) :local)))
    (is (= 2 (count @calls)))))

(deftest a-prior-answer
  (is (thrown? clojure.lang.ExceptionInfo (r/inscribe e/here "0000")))
  (is (thrown? clojure.lang.ExceptionInfo (r/inscribe (e/then e/here :local) "2")))
  (is (= [-1 -1 1] (r/page (e/answer e/here "1000"))))
  (is (= [-1 -1 -1] (r/page (e/answer e/here "1011"))))
  (is (= 8 (get-in (e/answer e/here :same) [:bill :units])))
  (is (= 10 (count (filter :home (map #(e/answer e/here %) e/replies)))))
  (is (= {:different {:hands 114 :same 79 :opposite 46 :sensitive 63 :same-four 28 :home 39}
          :equal {:hands 142 :same 120 :opposite 86 :sensitive 62 :same-four 55 :home 92}}
         (e/writing-count))))

(deftest full-survey
  (is (e/verify))
  (is (= {:status :matched :through true :lost true}
         (select-keys (e/compare-trips e/here) [:status :through :lost])))
  (is (:only-with-reader (e/compare-trips e/other))))
