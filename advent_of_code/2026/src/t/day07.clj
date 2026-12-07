(ns t.day07
  (:require [clojure.core.match :refer [match]]
            [clojure.set :as set]
            [clojure.string :as string]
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

(p "A is at 10606,13707")
[:S [:is-at [:name "A"] [:num "10606"] [:num "13707"]]]
(p "B is +17,-161 from A")
[:S [:is-from [:name "B"] [:num "+17"] [:num "-161"] [:name "A"]]]
(p "SHOVEL is between F and C")
[:S [:between [:name "SHOVEL"] [:name "F"] [:name "C"]]]

(defn parse
  [lines]
  (let [raw (->> lines
                 (map (fn [line]
                        (match (second (p line))
                          [:is-at [:name a] [:num y] [:num x]]
                          #_=> [a [:is-at [(->long y) (->long x)]]]
                          [:is-from [:name a] [:num dy] [:num dx] [:name b]]
                          #_=> [a [:is-from b [(->long dy) (->long dx)]]]
                          [:between [:name a] [:name b] [:name c]]
                          #_=> [a [:between b c]])))
                 (into {}))
        enrichment (->> raw
                        (mapcat (fn [[n r]]
                                  (match r
                                    [:is-at p]
                                    #_=> [[n [:is-at p]]]
                                    [:is-from a [dy dx]]
                                    #_=> [[n [:is-from a [dy dx]]]
                                          [a [:is-from n [(- dy) (- dx)]]]]
                                    [:between a b]
                                    #_=> [[n [:between a b]]
                                          [a [:minus n b]]
                                          [b [:minus n a]]]))))]
    (reduce (fn [acc [a r]]
              (if (acc a)
                acc
                (assoc acc a r)))
            raw
            enrichment)))

(defn resolve-position
  [rules label]
  (prn [:label label (get rules label)])
  (match (get rules label)
    [:is-at p] p
    [:is-from a [dy dx]] (let [[y x] (resolve-position rules a)]
                           [(+ y dy) (+ x dx)])
    [:between a b] (let [[ya xa] (resolve-position rules a)
                           [yb xb] (resolve-position rules b)]
                       [(/ (+ ya yb) 2) (/ (+ xa xb) 2)])
    [:minus n a] (let [[ya xa] (resolve-position rules a)
                       [yn xn] (resolve-position rules n)]
                   [(- (* 2 yn) ya) (- (* 2 xn) xa)])))

(defn part1
  [input]
  (resolve-position input "SHOVEL"))

(defn part2
  [input]
  (resolve-position input "X"))

(lib/check
  [part1 sample] [10185 13797]
  [part1 puzzle] [15794 14080]
  [part2 puzzle] 0)
