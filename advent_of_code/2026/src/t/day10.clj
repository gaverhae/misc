(ns ^:test-refresh/focus t.day10
  (:require [clojure.core.match :refer [match]]
            [clojure.set :as set]
            [clojure.string :as string]
            [instaparse.core :refer [parser]]
            [t.lib :as lib :refer [->long]]))

(defn parse
  [lines]
  (let [m (->> lines
               (map-indexed (fn [y line]
                              (->> line
                                   (keep-indexed (fn [x c]
                                                  (when (not= \space c)
                                                    [[y x] (case c
                                                             \# :wall
                                                             \@ :robot
                                                             \. :path
                                                             \S :shelter)]))))))
               (apply concat)
               (into {}))]
    {:maze (->> m
                (map (fn [[p c]] [p (if (= c :robot) :path c)]))
                (into {}))
     :robots (->> m
                  (filter (fn [[p c]] (= c :robot)))
                  (map key)
                  set)}))

(defn part1
  [{:keys [robots maze]}]
  (let [possible-moves (fn [[y x]]
                         (->> [[(inc y) x] [(dec y) x] [y (inc x)] [y (dec x)]]
                              (map (fn [p] [p (maze p)]))
                              (filter (fn [[p c]] (contains? #{:path :shelter} c)))
                              (map first)))
        M Long/MAX_VALUE]

    (->> robots
         (map (fn [r]
                (loop [to-check [[r 0]]
                       shortest-to {r 0}]
                  (or (->> to-check
                           (some (fn [[p cost]]
                                   (when (= (maze p) :shelter)
                                     cost))))
                      (let [nxt (->> to-check
                                     (mapcat (fn [[p c]]
                                               (->> (possible-moves p)
                                                    (map (fn [p] [p (inc c)]))
                                                    (remove (fn [[p c]]
                                                              (<= (shortest-to p M) c)))))))]
                        (recur nxt
                               (reduce (fn [acc [p c]]
                                         (update acc p (fnil min M) c))
                                       shortest-to nxt))))))))))

(defn part2
  [input]
  input)

(lib/check
  [part1 sample] 48384
  #_#_[part1 puzzle] 0
  #_#_[part2 sample] 0
  #_#_[part2 puzzle] 0)
