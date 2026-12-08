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
  (let [all-rules (->> lines
                       (map (fn [line]
                              (match (second (p line))
                                [:is-at [:name a] [:num y] [:num x]]
                                #_=> [:= [:ref a] [:lit [(->long y) (->long x)]]]
                                [:is-from [:name a] [:num dy] [:num dx] [:name b]]
                                #_=> [:= [:ref a] [:+ [:ref b] [:lit [(->long dy) (->long dx)]]]]
                                [:between [:name a] [:name b] [:name c]]
                                #_=> [:= [:ref a] [:div [:+ [:ref b] [:ref c]]]]))))
        forbidden-words (->> all-rules
                             (mapcat (fn [r]
                                    (match r
                                      [:= [:ref a] [:lit _]] [a]
                                      [:= [:ref a] [:+ [:ref b] _]] [a b]
                                      [:= [:ref a] [:div [:+ [:ref b] [:ref c]]]] [a b c])))
                             frequencies
                             (filter (fn [[value occurrences]]
                                       (= occurrences 1)))
                             (map key)
                             set)
        actual-rules (->> all-rules
                          (map (fn [r]
                                 [(match r
                                    [:= [:ref a] [:lit _]] [a]
                                    [:= [:ref a] [:+ [:ref b] _]] [a b]
                                    [:= [:ref a] [:div [:+ [:ref b] [:ref c]]]] [a b c])
                                  r]))
                          (map (fn [[words rule]] [(set words) rule]))
                          (remove (fn [[words rule]]
                                    (seq (set/intersection words (disj forbidden-words "SHOVEL" "X")))))
                          (map second))]
    (prn [:parse (count all-rules) (count actual-rules)])
    actual-rules))

(defn simplify-expr
  [expression]
  (->> expression
       (postwalk
         (fn [form]
           (match [form]
             [[:- [:- a]]] a
             [[:- a b]] [:+ a [:- b]]
             [[:- [:lit [y x]]]] [:lit [(- y) (- x)]]
             [[:+ [:lit [0 0]] a]] a
             [[:+ [:lit [y1 x1]] [:lit [y2 x2]]]] [:lit [(+ y1 y2) (+ x1 x2)]]

             [[:+ a [:lit b]]] [:+ [:lit b] a]
             [[:+ [:lit a] [:+ [:lit b] c]]] [:+ [:+ [:lit a] [:lit b]] c]
             [[:+ [:+ [:lit a] b] [:lit c]]] [:+ [:+ [:lit a] [:lit c]] b]
             [[:+ [:+ [:lit a] b] [:+ [:lit c] d]]] [:+ [:+ [:lit a] [:lit c]] [:+ b d]]
             [[:- [:+ a b]]] [:+ [:- a] [:- b]]

             [[:= [:- a] b]] [:= a [:- b]]

             [[:= [:lit a] rhs]] [:= rhs [:lit a]]
             [[:= [:+ [:lit a] lhs] rhs]] [:= lhs [:- rhs [:lit a]]]

             [[:= lhs [:+ [:ref r] rhs]]] [:= [:ref r] [:- lhs rhs]]
             [[:= lhs [:+ rhs [:ref r]]]] [:= [:ref r] [:- lhs rhs]]
             [[:= [:+ [:ref r] lhs] rhs]] [:= [:ref r] [:- rhs lhs]]
             [[:= [:+ lhs [:ref r]] rhs]] [:= [:ref r] [:- rhs lhs]]

             [[:div [:+ a b]]] [:+ [:div a] [:div b]]
             [[:mult [:+ a b]]] [:+ [:mult a] [:mult b]]
             [[:div [:mult a]]] a
             [[:mult [:div a]]] a
             [[:div [:lit [y x]]]] [:lit [(/ y 2) (/ x 2)]]
             [[:mult [:lit [y x]]]] [:lit [(* y 2) (* x 2)]]
             [[:= [:+ [:div a] lhs] rhs]] [:= a [:mult [:- rhs lhs]]]
             [[:= [:+ a b] c]] [:= a [:- c b]]

             [[:= [:div a] b]] [:= a [:mult b]]
             [[:= [:mult a] b]] [:= a [:div b]]

             [[:mult [:- a]]] [:- [:mult a]]
             [[:div [:- a]]] [:- [:div a]]

             [_] form)))))

(defn replace-expr
  [reference replacement]
  (fn [expression]
    (->> expression
         (postwalk
           (fn [form]
             (if (= form [:ref reference])
               replacement
               form))))))

(def mt-q clojure.lang.PersistentQueue/EMPTY)

(defn solve
  [exprs label]
  (loop [exprs (into mt-q exprs)
         last-expr nil]
    (let [[expr exprs] ((juxt peek pop) exprs)]
      (match expr
        [:= [:ref label] [:lit a]] a
        [:= [:ref label] a] (if (= expr last-expr)
                              (do
                                (prn [:count (count exprs)])
                                (prn [:exprs (seq exprs)])
                                (prn [:expr expr])
                                  :error)
                              (recur (conj exprs (simplify-expr expr))
                                     expr))
        [:= [:ref r] a] (recur (->> exprs (map (replace-expr r a)) (into mt-q))
                               last-expr)
        _ (let [se (simplify-expr expr)]
            (when (= se expr)
              (throw (ex-info "not simplified" {:expr expr
                                                :exprs (count exprs)})))
            (recur (conj exprs se)
                   last-expr))))))

(defn part1
  [input]
  input
  (solve input "SHOVEL"))

(defn part2
  [input]
  (solve input "X"))

(lib/check
  [part1 sample] [10185 13797]
  [part1 puzzle] [15794 14080]
  [part2 puzzle] 0)
