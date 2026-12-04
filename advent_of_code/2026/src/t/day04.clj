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

(defn matches?
  [pattern to-match]
  (loop [matched []
         pattern pattern
         to-match to-match]
    (cond
      (empty? to-match) true
      (empty? pattern) (recur [] matched to-match)
      :else
      (let [[p & pattern] pattern
            [t & to-match] to-match]
        (cond (= p t) (recur (conj matched p) pattern to-match)
              (= \? p) (recur (conj matched t) pattern to-match)
              (= \? t) (recur (conj matched p) pattern to-match)
              :else false)))))

(defn minimal-prefix
  [p]
  (loop [n 1]
    (cond (= n (count p)) n
          (matches? (take n p) p) n
          :else (recur (inc n)))))

(defn part1
  [input]
  (->> input
       (map minimal-prefix)
       (reduce + 0)))

(defn part2
  [input]
  (->> input
       (apply str)
       #_one-barcode))

(lib/check
  [part1 sample] 16
  [part1 puzzle] 8027
  #_#_[part2 ["rro??" "?g" "?g???" "??r?????" "??g?" "??"
          "yy?v?o" "???v" "b?g??" "?y??v?or" "????r?o"
          "??" "?????" "?r??v?r"]] 16
  #_#_[part2 puzzle] 0)
