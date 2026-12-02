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

(defn part1
  [input]
  (->> (cons 0 input)
       (partition 2 1)
       (map (fn [[a b]]
              (let [d (- b a)]
                (if (pos? d)
                  d
                  (+ 6 d)))))
       (reduce + 0)))

(defn part2
  [input]
  input)

(lib/check
  [part1 sample] 16
  [part1 puzzle] 3660
  #_#_[part2 sample] 0
  #_#_[part2 puzzle] 0)
