(ns ^:test-refresh/focus t.day01
  (:require [clojure.core.match :refer [match]]
            [clojure.set :as set]
            [clojure.string :as string]
            [instaparse.core :refer [parser]]
            [t.lib :as lib :refer [->long]]))

(defn parse
  [lines]
  (->> lines (map ->long)))

(defn part1
  [input]
  (->> input
       frequencies
       (sort-by second)
       (reverse)
       (take 3)
       (map first)
       (reduce * 1)))

(defn part2
  [input]
  input)

(lib/check
  [part1 sample] 186276
  [part1 puzzle] 261880080
  #_#_[part2 sample] 0
  #_#_[part2 puzzle] 0)
