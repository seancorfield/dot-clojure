(ns dev.keybindings
  (:require [clojure-cli.repl.api.input :as input]))

;; Docs: https://github.com/clojure/clojure-cli.repl/blob/main/doc/keys.md

(defn install [reader]
  ;; Example: a command that inserts `tap->` at the cursor, on C-t
  (input/add-command reader "insert-tap->"
                     (fn [] (.write (.getBuffer reader) "tap->"))
                     {:key "C-x t"}))
