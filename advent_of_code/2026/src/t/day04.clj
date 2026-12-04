(ns ^:test-refresh/focus t.day04
  (:require [clojure.core.match :refer [match]]
            [clojure.set :as set]
            [clojure.string :as string]
            [instaparse.core :refer [parser]]
            [t.lib :as lib :refer [->long]]))

(defn parse
  [lines]
  lines)

(def colors #{\r \o \y \g \b \v})

(defn repeats?
  [prefix full]
  (loop [prefix (cycle prefix)
         full full]
    (if (empty? full)
      true
      (let [[p & prefix] prefix
            [f & full] full]
        (if (or (= f \?) (= f p))
          (recur prefix full)
          false)))))

(defn append-char
  [s c]
  (if (= c \?)
    (map (fn [c] (conj s c)) colors)
    [(conj s c)]))

(defn one-barcode
  [b]
  (let [max-length (count b)]
    (loop [[tc & to-check] (append-char [] (first b))]
      (let [length (count tc)]
        (cond (= length max-length) length
              (repeats? tc b) length
              :else
              (let [next-char (get b length)]
                (recur (doall (concat to-check
                                      (append-char tc next-char))))))))))

(defn part1
  [input]
  (->> input
       (map one-barcode)
       (reduce + 0)))

(defn part2
  [input]
  (->> input
       (apply str)
       one-barcode))

(lib/check
  [part1 sample] 16
  [part1 puzzle] 8027
  [part2 ["rro??" "?g" "?g???" "??r?????" "??g?" "??"
          "yy?v?o" "???v" "b?g??" "?y??v?or" "????r?o"
          "??" "?????" "?r??v?r"]] 16
  #_#_[part2 puzzle] 0)
