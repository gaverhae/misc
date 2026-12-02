(ns ^:test-refresh/focus t.day02
  (:require [clojure.core.match :refer [match]]
            [clojure.set :as set]
            [clojure.string :as string]
            [instaparse.core :refer [parser]]
            [t.lib :as lib :refer [->long]]))

(def pattern
  (->> "roygbv"
       (map-indexed (comp vec reverse vector))
       (into {})))

(defn parse
  [lines]
  (->> lines
       first
       (map pattern)))

(defn distance
  [[a b]]
  (let [d (- b a)]
    (if (pos? d)
      d
      (+ 6 d))))

(defn part1
  [input]
  (->> (cons 0 input)
       (partition 2 1)
       (map distance)
       (reduce + 0)))

(defn part2
  [input]
  (loop [colors input
         current-color 0
         travelled 0]
    (if (empty? colors)
      travelled
      (let [[c & colors] (->> colors
                              (sort-by (fn [x]
                                         (distance [current-color x])))
                              reverse)]
        (recur colors
               (long c)
               (long (+ travelled (distance [current-color c]))))))))

(lib/check
  [part1 sample] 16
  [part1 "roygbv"] 11
  [part1 "vbgyor"] 30
  [part1 "vvvvvv"] 35
  [part1 puzzle] 3660
  [part2 "vrvbvg"] 33
  [part2 "groovyyoyo"] 55
  [part2 "roygbvroygbvroygbv"] 103
  [part2 puzzle] 6067)
