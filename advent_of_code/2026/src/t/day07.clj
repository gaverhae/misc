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

(defn v
  [op [y1 x1] [y2 x2]]
  [(op y1 y2) (op x1 x2)])

(defn simplify-expr
  [expression]
  (->> expression
       (postwalk
         (fn [form]
           (match [form]
             [[:+ a]] a
             [[:- a b]] [:+ a [:- b]]
             [[:- [:lit [y x]]]] [:lit [(- y) (- x)]]

             [[:+ a [:lit [0 0]]]] a
             [[:+ [:lit [0 0]] a]] a
             [[:- a [:lit [0 0]]]] a
             [[:- [:lit [0 0]] a]] a

             [[:+ a [:+ b c]]] [:+ a b c]
             [[:+ [:+ a b] c]] [:+ a b c]

             [([:+ [:lit a] [:lit b] & r] :seq)] (apply vector :+ [:lit (v + a b)] r)
             [([:+ a b c & r] :seq)] (let [terms (cons a (cons b (cons c r)))
                                           lit? (fn [t] (= :lit (first t)))
                                           lits (->> terms (filter lit?))
                                           others (->> terms (remove lit?))]
                                       (apply vector :+ (concat lits others)))
             [[:+ [:lit a] [:lit b]]] [:lit (v + a b)]
             [[:- [:lit a] [:lit b]]] [:lit (v - a b)]
             [[:+ [:+ [:ref r] [:lit a]] [:lit b]]] [:+ [:ref r] [:lit (v + a b)]]
             [[:= [:+ lhs [:lit x]] [:+ rhs [:lit y]]]] [:= lhs [:+ rhs [:- [:lit y] [:lit x]]]]
             [[:div [:lit [y x]]]] [:lit [(/ y 2) (/ x 2)]]
             [[:= lhs [:+ [:ref r] rhs]]] [:= [:ref r] [:- lhs rhs]]
             [[:= lhs [:+ rhs [:ref r]]]] [:= [:ref r] [:- lhs rhs]]
             [[:= [:div a] [:div b]]] [:= a b]
             [[:= [:+ [:div a] [:div b]] [:+ [:div c] [:div d]]]] [:= [:+ a b] [:+ c d]]
             [[:= [:+ [:ref r] lhs] rhs]] [:= [:ref r] [:- rhs lhs]]
             [([:div [:+ & r]] :seq)] (apply vector :+ (->> r (map (fn [t] [:div t]))))
             [([:mult [:+ & r]] :seq)] (apply vector :+ (->> r (map (fn [t] [:mult t]))))
             [[:- [:+ [:ref r] [:lit a]] [:lit b]]] [:+ [:ref r] [:lit (v - a b)]]
             [[:= [:+ [:div [:ref r1]] [:div [:ref r2]]] a]] [:= [:ref r1] [:mult [:- a [:div [:ref r2]]]]]
             [[:= a [:+ [:div [:ref r1]] [:div [:ref r2]]]]] [:= [:ref r1] [:mult [:- a [:div [:ref r1]]]]]
             [[:div [:mult a]]] a
             [[:mult [:div a]]] a
             [[:mult [:lit [y x]]]] [:lit [(* y 2) (* x 2)]]
             [[:= [:lit a] [:+ rhs [:lit b]]]] [:= rhs [:- [:lit a] [:lit b]]]
             [[:= [:- lhs [:lit x]] [:- rhs [:lit y]]]] [:= lhs [:+ rhs [:- [:lit x] [:lit y]]]]
             [[:mult [:- a b]]] [:- [:mult a] [:mult b]]
             [[:= [:lit x] [:- [:+ [:lit y] [:div [:ref r]]] [:lit z]]]] [:= [:ref r] [:mult [:+ [:lit z] [:- [:lit x] [:lit z]]]]]
             [[:= [:lit x] [:+ [:lit y] [:div [:ref r]]]]] [:= [:ref r] [:- [:lit x] [:lit y]]]
             [([:= [:+ [:lit a] & r] [:lit b]] :seq)] [:= (apply vector :+ r) [:+ [:lit a] [:lit b]]]

             [[:= [:+ [:div [:ref r]] [:lit x]] rhs]] [:= [:ref r] [:mult [:- rhs [:lit x]]]]
             [[:= rhs [:+ [:div [:ref r]] [:lit x]]]] [:= [:ref r] [:mult [:- rhs [:lit x]]]]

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
                              :error
                              (recur (conj exprs (simplify-expr expr))
                                     expr))
        [:= [:ref r] a] (recur (->> exprs (map (replace-expr r a)) (into mt-q))
                               last-expr)
        _ (let [se (simplify-expr expr)]
            (when (= se expr)
              (throw (ex-info "not simplified" {:expr expr
                                                :exprs (count exprs)})))
            (recur (conj exprs (simplify-expr expr))
                   last-expr))))))

(match [[1 2 3]]
  [([1 & r] :seq)] r)

(defn part1
  [input]
  (solve input "SHOVEL"))

(defn part2
  [input]
  (solve input "X"))

(lib/check
  [part1 sample] [10185 13797]
  [part1 puzzle] [15794 14080]
  [part2 puzzle] 0)
