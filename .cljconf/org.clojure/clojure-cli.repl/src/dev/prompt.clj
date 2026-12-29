(ns dev.prompt
  (:require
    [clojure-cli.repl.api.output :as output]
    [clojure-cli.repl.api.session :as session])
  (:import
    [java.time LocalTime]
    [java.time.format DateTimeFormatter]))

;; Docs: https://github.com/clojure/clojure-cli.repl/blob/main/doc/prompts.md

(def fade-out-chars "▓▒░")
(def fade-in-chars "░▒▓")
(def ok-mark "✓")
(def error-mark "✗")
(def megabyte (* 1024 1024))
(def gigabyte (* 1024 megabyte))
(def clock-format (DateTimeFormatter/ofPattern "HH:mm:ss"))

(def color-schemes
  {:retro {:ns {:fg :bright-white :bg :blue}
           :ok {:fg :black :bg :green}
           :error {:fg :bright-white :bg :red}
           :time {:fg :black :bg :yellow}
           :heap {:fg :black :bg :cyan}
           :clock {:fg :bright-white :bg :magenta}
           :arrow {:fg :bright-green}}
   :dark {:ns {:fg 252 :bg 238}
          :ok {:fg 108 :bg 236}
          :error {:fg 174 :bg 236}
          :time {:fg 246 :bg 235}
          :heap {:fg 109 :bg 234}
          :clock {:fg 250 :bg 237}
          :arrow {:fg 108}}
   :light {:ns {:fg 236 :bg 252}
           :ok {:fg 65 :bg 254}
           :error {:fg 131 :bg 254}
           :time {:fg 242 :bg 255}
           :heap {:fg 60 :bg 253}
           :clock {:fg 238 :bg 250}
           :arrow {:fg 65}}})

(def scheme (get color-schemes :dark))

(defn eval-time-text []
  (when-let [nanos (:clojure-cli.repl/nanos @session/last-response)]
    (cond
      (< nanos 1000) (str nanos "ns")
      (< nanos 1000000) (str (quot nanos 1000) "µs")
      :else (str (quot nanos 1000000) "ms"))))

(defn heap-text
  "Amount of used server heap of total available after last eval."
  []
  (let [{:clojure-cli.repl/keys [heap-used heap-max]} @session/last-response]
    (when heap-used
      (str (quot heap-used megabyte) "M/" (quot heap-max gigabyte) "G"))))

(defn segment [scheme-key text]
  (when text
    {:text (str " " text " ") :style (get scheme scheme-key)}))

(defn join-with-fades [segments]
  (mapcat (fn [[left-segment right-segment]]
            (let [fade-style {:fg (:bg (:style left-segment))
                              :bg (:bg (:style right-segment))}]
              [left-segment {:text fade-out-chars :style fade-style}]))
          (partition 2 1 [nil] segments)))

(defn display-width [segments]
  (reduce + (map count (map :text segments))))

(defn prompt []
  (let [response @session/last-response
        status (when response
                 (if (:ex response)
                   (segment :error error-mark)
                   (segment :ok ok-mark)))
        left (remove nil? [(segment :ns @session/current-ns)
                           status
                           (segment :time (eval-time-text))
                           (segment :heap (heap-text))])
        left-segments (vec (join-with-fades left))
        clock-background (:bg (get scheme :clock))
        clock-segments [{:text fade-in-chars :style {:fg clock-background}}
                        (segment :clock (.format (LocalTime/now) clock-format))
                        {:text fade-out-chars :style {:fg clock-background}}]
        padding-width (max 0 (- (output/width)
                                (display-width left-segments)
                                (display-width clock-segments)))
        padding {:text (apply str (repeat padding-width " "))}
        input-line {:text "❯ " :style (assoc (get scheme :arrow) :bold true)}]
    (-> left-segments
        (conj padding)
        (into clock-segments)
        (conj {:text "\n"} input-line))))
