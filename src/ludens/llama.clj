(ns ludens.llama
  "Optional local reader. Only this namespace needs the JSON library."
  (:require [clojure.data.json :as json]
            [clojure.string :as str]
            [ludens.lesson :as lesson])
  (:import [java.net URI]
           [java.net.http HttpClient HttpRequest HttpRequest$BodyPublishers HttpResponse$BodyHandlers]
           [java.time Duration]))

(def ^:private client (delay (HttpClient/newHttpClient)))

(defn- request [prompt]
  (let [body (json/write-str (assoc (:parameters lesson/format-v1) :prompt prompt))
        req (-> (HttpRequest/newBuilder (URI/create "http://127.0.0.1:18783/completion"))
                (.timeout (Duration/ofSeconds 60))
                (.header "Content-Type" "application/json")
                (.header "Authorization" (str "Bearer " (str/trim (slurp "local/llama/server.key"))))
                (.POST (HttpRequest$BodyPublishers/ofString body))
                (.build))
        res (.send ^HttpClient @client req (HttpResponse$BodyHandlers/ofString))]
    (when-not (= 200 (.statusCode res))
      (throw (ex-info "Consultation failed." {:status (.statusCode res) :detail (.body res)})))
    (json/read-str (.body res) :key-fn keyword)))

(defn read-four [reader prompt]
  (let [{:keys [content tokens_evaluated model truncated completion_probabilities]} (request prompt)]
    (when-not (and (#{:q4 :q8} reader) (= model (str "ludens-" (name reader)))
                   (false? truncated) (re-matches #"[01]{4}" content)
                   (= 4 (count completion_probabilities)))
      (throw (ex-info "Check the active reader, context and four bits."
                      {:asked reader :received model :truncated truncated :reply content})))
    {:bits content :tokens tokens_evaluated :logp (mapv :logprob completion_probabilities)}))

(defn hear [reader instruction]
  (lesson/consult (partial read-four reader) instruction))

(defn record! [reader instructions file]
  (lesson/save! file {:reader reader :format lesson/format-v1
                      :cards (mapv #(hear reader %) instructions)}))
