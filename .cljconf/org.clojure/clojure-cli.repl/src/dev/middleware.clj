(ns dev.middleware
  (:require
    [clojure-cli.repl.middleware :as mw]
    [nrepl.transport :as transport]))

;; Docs: https://github.com/clojure/clojure-cli.repl/blob/main/doc/middleware.md

;; Add the server heap to the final response of each eval
(def heap
  (mw/assoc-response
    (fn []
      (let [runtime (Runtime/getRuntime)]
        {:clojure-cli.repl/heap-used (- (.totalMemory runtime) (.freeMemory runtime))
         :clojure-cli.repl/heap-max (.maxMemory runtime)}))))

;; Add the time of each eval to its final response.
;; The timer starts before the eval, which assoc-response cannot do.
(defn timed-transport [transport start]
  (reify transport/Transport
    (recv [_] (transport/recv transport))
    (recv [_ timeout] (transport/recv transport timeout))
    (send [_ response]
      (let [done? (contains? (:status response) :done)
            nanos (- (System/nanoTime) start)]
        (transport/send transport (if done?
                                    (assoc response :clojure-cli.repl/nanos nanos)
                                    response))))))

(defn timing [handler]
  (fn [message]
    (let [eval? (contains? #{"eval" "load-file"} (:op message))]
      (if eval?
        (handler (update message :transport timed-transport (System/nanoTime)))
        (handler message)))))

(def middleware
  (comp timing heap))
