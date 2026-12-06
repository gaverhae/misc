(ns ^:test-refresh/focus t.day06
  (:require [clojure.core.match :refer [match]]
            [clojure.set :as set]
            [clojure.string :as string]
            [instaparse.core :refer [parser]]
            [t.lib :as lib :refer [->long]]))

(defn parse
  [lines]
  (->> lines
       (map (fn [line]
              (let [[_ from to] (re-matches #"(\d+)-(\d+(,\d+)*)" line)
                    to (string/split to #",")]
                [(->long from) (mapv ->long to)])))
       (reduce (fn [acc [from to]]
                 (reduce (fn [acc t]
                           (-> acc
                               (update from (fnil conj #{}) t)
                               (update t (fnil conj #{}) from)))
                         acc
                         to))
               {})))

(defn part1
  [input]
  (loop [cur input]
    (prn [:size (count cur)])
    (if (= 1 (count cur))
      (key (first cur))
      (let [contour (->> cur
                         (filter (fn [[from to]] (not= 4 (count to))))
                         (map key)
                         set)]
        (recur (->> (reduce dissoc cur contour)
                    (map (fn [[from to]]
                           [from (set/difference to contour)]))
                    (into {})))))))

(defn part2
  [input]
  input)

(lib/check
  [part1 sample] 6
  [part1 puzzle] 1252
  #_#_[part2 sample] 0
  #_#_[part2 puzzle] 0)
