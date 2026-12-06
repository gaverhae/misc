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

(defn find-contour
  [connections]
  (let [corners (->> connections
                     (filter (fn [[from to]] (= 2 (count to))))
                     (map key)
                     set)]
    (loop [contour-so-far #{(first corners)}]
      (if (set/subset? corners contour-so-far)
        contour-so-far
        (recur (set/union
                 contour-so-far
                 (->> contour-so-far
                      (mapcat (fn [cell]
                                (->> (connections cell)
                                     (filter #(>= 3 (count (connections %)))))))
                      set)))))))

(defn part1
  [input]
  (loop [cur input]
    (if (= 1 (count cur))
      (key (first cur))
      (recur (reduce dissoc cur (find-contour cur))))))

(defn part2
  [input]
  input)

(lib/check
  [part1 sample] 6
  [part1 puzzle] 0
  #_#_[part2 sample] 0
  #_#_[part2 puzzle] 0)
