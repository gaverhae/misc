(ns ^:test-refresh/focus t.day01
  (:require [clojure.core.match :refer [match]]
            [clojure.set :as set]
            [clojure.string :as string]
            [instaparse.core :refer [parser]]
            [t.lib :as lib :refer [->long]]))

(defn parse
  [lines]
  (->> lines (map ->long)))

(defn solve
  [direction input]
  (->> input
       frequencies
       (sort-by (comp direction second))
       (reverse)
       (take 3)
       (map first)
       (reduce * 1)))

(defn part1
  [input]
  (solve + input))

(defn part2
  [input]
  (solve - input))

(lib/check
  [part1 sample] 186276
  [part1 puzzle] 261880080
  [part2 sample] 193050
  [part2 puzzle] 80366627)
