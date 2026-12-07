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

(p "A is at 10606,13707")
[:S [:is-at [:name "A"] [:num "10606"] [:num "13707"]]]
(p "B is +17,-161 from A")
[:S [:is-from [:name "B"] [:num "+17"] [:num "-161"] [:name "A"]]]
(p "SHOVEL is between F and C")
[:S [:between [:name "SHOVEL"] [:name "F"] [:name "C"]]]

(defn parse
  [lines]
  (->> lines
       (map (fn [line]
              (match (second (p line))
                [:is-at [:name a] [:num y] [:num x]]
                #_=> [:= [:ref a] [:lit [(->long y) (->long x)]]]
                [:is-from [:name a] [:num dy] [:num dx] [:name b]]
                #_=> [:= [:ref a] [:+ [:ref b] [:lit [(->long dy) (->long dx)]]]]
                [:between [:name a] [:name b] [:name c]]
                #_=> [:= [:ref a] [:div [:+ [:ref b] [:ref c]]]])))))

(defn solve
  [exprs label]
  (let [set-value? (fn [e]
                     (match e
                       [:= [:ref x] [:lit v]] [x v]
                       _ nil))
        step (fn [exprs r]
               (let [r (->> exprs
                            (keep set-value?)
                            (reduce (fn [acc [k v]] (assoc acc k v)) r))
                     exprs (->> exprs
                                (remove set-value?)
                                (map (fn [e]
                                       (->> e
                                            (postwalk
                                              (fn [c]
                                                (match c
                                                  [:ref v] (if (contains? r v)
                                                             [:lit (get r v)]
                                                             c)
                                                  _ c))))))
                                (map (fn [e]
                                       (->> e
                                            (postwalk
                                              (fn [c]
                                                (match c
                                                  [:+ [:lit [ya xa]] [:lit [yb xb]]]
                                                  #_=> [:lit [(+ ya yb) (+ xa xb)]]
                                                  _ #_=> c))))))
                                (map (fn [e]
                                       (->> e
                                            (postwalk
                                              (fn [c]
                                                (match c
                                                  [:div [:lit [y x]]]
                                                  #_=> [:lit [(/ y 2) (/ x 2)]]
                                                  _ #_=> c)))))))]
                 [exprs r]))]
    (loop [old nil
           [exprs r] [exprs {}]]
      (prn [:exprs exprs])
      (prn [:r r])
      (Thread/sleep 1000)
      (if (contains? r label)
        (get r label)
        (if (= old exprs)
          :error
          (recur exprs (step exprs r)))))))

(defn part1
  [input]
  (solve input "SHOVEL"))

(defn part2
  [input]
  )

(lib/check
  [part1 sample] [10185 13797]
  [part1 puzzle] [15794 14080]
  #_#_[part2 puzzle] 0)
