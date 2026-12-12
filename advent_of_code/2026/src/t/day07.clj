(ns t.day07
  (:require [clojure.core.match :refer [match]]
            [clojure.set :as set]
            [clojure.string :as string]
            [clojure.walk :refer [postwalk]]
            [instaparse.core :refer [parser]]
            [t.lib :as lib :refer [->long]]))

(def p
  (parser
    "S := is-at | is-from | between
     is-at := name <' is at '> num <','> num
     is-from := name <' is '> num <','> num <' from '> name
     between := name <' is between '> name <' and '> name
     name := #'[^ ]+'
     num := #'[-+]?\\d+'"))

(defn parse
  [lines]
  (->> lines
       (map (fn [line]
              (match (second (p line))
                [:is-at [:name a] [:num y] [:num x]] {a {:y (->long y), :x (->long x)}}
                [:is-from [:name a] [:num dy] [:num dx] [:name b]] {a {:y (->long dy)
                                                                       :x (->long dx)
                                                                       b 1}
                                                                    b {:y (- (->long dy))
                                                                       :x (- (->long dx))
                                                                       a 1}}
                [:between [:name a] [:name b] [:name c]] {a {b 1/2, c 1/2}
                                                          b {a 2, c -1}
                                                          c {a 2, b -1}})))
       set))

(defn simplify
  [expr]
  (->> expr
       (keep (fn [[k v]] (when (not (zero? v)) [k v])))
       (into {})))

(defn replace-in
  [expr reference replacement]
  (let [coeff (get expr reference 0)]
    (simplify (reduce (fn [acc [k v]]
                        (update acc k (fn [old] (+ (or old 0) (* coeff v)))))
                      (dissoc expr reference)
                      replacement))))

(defn extract
  [rules target]
  (->> rules
       (keep (fn [rule]
               (when (contains? rule target)
                 (let [rep (get rule target)]
                   [rep
                    (->> (disj rules rule)
                         (map (fn [rule]
                                (->> rule
                                     (map (fn [[rf expr]]
                                            [rf (replace-in expr rf rep)]))
                                     (into {}))))
                         set)]))))))

(defn solve
  [rules target]
  (loop [to-check (extract rules target)]
    (if (empty? to-check)
      :error
      (let [[[expr rules] & to-check] to-check]
        (if (= #{:x :y} (set (keys expr)))
          expr
          (let [k (->> (keys expr) (remove #{:x :y}) first)]
            (recur (->> (extract rules k)
                        (map (fn [[rep rules]]
                               [(replace-in expr k rep) rules]))
                        (concat to-check)))))))))

(defn part1
  [input]
  (solve input "SHOVEL"))

(defn part2
  [input]
  (solve input "X"))

(lib/check
  [part1 sample] {:y 10185, :x 13797}
  [part1 puzzle] {:y 15794, :x 14080}
  [part2 puzzle] {:y 11968, :x 14206})
