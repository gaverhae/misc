(ns ^:test-refresh/focus t.day12
  (:require [clojure.core.match :refer [match]]
            [clojure.set :as set]
            [clojure.string :as string]
            [instaparse.core :refer [parser]]
            [t.lib :as lib :refer [->long]]))

(defn parse
  [lines]
  (->> lines
       (partition-by #{""})
       (partition-by #{["" ""]})
       (remove #{[["" ""]]})
       (map (fn [[[room] _ rec _ m]]
              (let [[_ room] (re-matches #"Room \"(.)\":" room)]
                [room
                 {:recursive (->> rec
                                  (map-indexed (fn [y line]
                                                 (->> line
                                                      (map-indexed (fn [x c]
                                                                     [[y x] (str c)])))))
                                  (apply concat)
                                  (into {}))
                  :mundane (->> m
                                (map-indexed (fn [y line]
                                               (->> line
                                                    (map-indexed (fn [x c]
                                                                   [[y x] (str c)])))))
                                (apply concat)
                                (into {}))}])))))

(defn part1
  [input]
  input)

(defn part2
  [input]
  input)

(lib/check
  [part1 sample] 0
  #_#_[part1 puzzle] 0
  #_#_[part2 sample] 0
  #_#_[part2 puzzle] 0)
