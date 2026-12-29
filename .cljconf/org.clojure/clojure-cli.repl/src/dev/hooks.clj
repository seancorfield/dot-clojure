(ns dev.hooks)

(defn eval-hook [default-eval]
  (fn [form]
    (default-eval form)))

(defn print-hook [default-print]
  (fn [value writer _options]
    (default-print value writer)))

(defn caught-hook [default-caught]
  (fn [throwable]
    (default-caught throwable)))
