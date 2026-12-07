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
             [[:- [:- a]]] a
             [[:- a b]] [:+ a [:- b]]
             [[:- [:lit [y x]]]] [:lit [(- y) (- x)]]

             [[:+ a [:lit [0 0]]]] a
             [[:+ [:lit [0 0]] a]] a
             [[:- a [:lit [0 0]]]] a
             [[:- [:lit [0 0]] a]] [:- a]

             [[:+ [:lit a] [:lit b]]] [:lit (v + a b)]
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
            (recur (conj exprs (simplify-expr expr))
                   last-expr))))))

[:expr [:= [:ref "X"] [:+ [:lit [-81 -236N]] [:+ [:+ [:+ [:+ [:+ [:+ [:lit [260 -698]] [:+ [:ref "CG"] [:ref "KR"]]] [:- [:ref "HMCPDJ"]]] [:+ [:- [:div [:div [:ref "GRG"]]]] [:+ [:lit [-51/4 -61/4]] [:+ [:+ [:+ [:lit [-119 170]] [:+ [:- [:div [:ref "HJMP"]]] [:- [:div [:ref "MK"]]]]] [:+ [:div [:div [:ref "QWSSF"]]] [:+ [:lit [18 -219/4]] [:+ [:div [:div [:div [:ref "JTHP"]]]] [:div [:div [:div [:ref "DWQCPQ"]]]]]]]] [:+ [:lit [-51/4 -61/4]] [:div [:div [:ref "GRG"]]]]]]]] [:+ [:lit [-65 349/2]] [:+ [:+ [:+ [:+ [:+ [:lit [65 -349/2]] [:+ [:div [:div [:ref "CG"]]] [:div [:div [:ref "KR"]]]]] [:- [:div [:div [:ref "HMCPDJ"]]]]] [:+ [:- [:div [:div [:div [:div [:ref "GRG"]]]]]] [:+ [:lit [-51/16 -61/16]] [:+ [:+ [:+ [:lit [-119/4 85/2]] [:+ [:- [:div [:div [:div [:ref "HJMP"]]]]] [:- [:div [:div [:div [:ref "MK"]]]]]]] [:+ [:div [:div [:div [:div [:ref "QWSSF"]]]]] [:+ [:lit [9/2 -219/16]] [:+ [:div [:div [:div [:div [:div [:ref "JTHP"]]]]]] [:div [:div [:div [:div [:div [:ref "DWQCPQ"]]]]]]]]]] [:+ [:lit [-51/16 -61/16]] [:div [:div [:div [:div [:ref "GRG"]]]]]]]]]] [:+ [:div [:div [:div [:div [:ref "GRG"]]]]] [:+ [:lit [51/16 61/16]] [:+ [:+ [:+ [:lit [119/4 -85/2]] [:+ [:div [:div [:div [:ref "HJMP"]]]] [:div [:div [:div [:ref "MK"]]]]]] [:+ [:- [:div [:div [:div [:div [:ref "QWSSF"]]]]]] [:+ [:lit [-9/2 219/16]] [:+ [:- [:div [:div [:div [:div [:div [:ref "JTHP"]]]]]]] [:- [:div [:div [:div [:div [:div [:ref "DWQCPQ"]]]]]]]]]]] [:+ [:lit [51/16 61/16]] [:- [:div [:div [:div [:div [:ref "GRG"]]]]]]]]]]] [:div [:div [:ref "HMCPDJ"]]]]]] [:- [:div [:ref "CS"]]]] [:div [:ref "CS"]]]]]]

[:+
 [:lit [-81 -236N]]
 [:lit [260 -698]]
 [:ref "CG"]
 [:ref "KR"]
 [:- [:ref "HMCPDJ"]]
 [:- [:div [:div [:ref "GRG"]]]]
 [:lit [-51/4 -61/4]]
 [:lit [-119 170]]
 [:- [:div [:ref "HJMP"]]]
 [:- [:div [:ref "MK"]]]
 [:div [:div [:ref "QWSSF"]]]
 [:lit [18 -219/4]]
 [:div [:div [:div [:ref "JTHP"]]]]
 [:div [:div [:div [:ref "DWQCPQ"]]]]
 [:lit [-51/4 -61/4]]
 [:div [:div [:ref "GRG"]]]
 [:lit [-65 349/2]]
 [:lit [65 -349/2]]
 [:div [:div [:ref "CG"]]]
 [:div [:div [:ref "KR"]]]
 [:- [:div [:div [:ref "HMCPDJ"]]]]
 [:- [:div [:div [:div [:div [:ref "GRG"]]]]]]
 [:lit [-51/16 -61/16]]
 [:lit [-119/4 85/2]]
 [:- [:div [:div [:div [:ref "HJMP"]]]]]
 [:- [:div [:div [:div [:ref "MK"]]]]]
 [:div [:div [:div [:div [:ref "QWSSF"]]]]]
 [:lit [9/2 -219/16]]
 [:div [:div [:div [:div [:div [:ref "JTHP"]]]]]]
 [:div [:div [:div [:div [:div [:ref "DWQCPQ"]]]]]]
 [:lit [-51/16 -61/16]]
 [:div [:div [:div [:div [:ref "GRG"]]]]]
 [:div [:div [:div [:div [:ref "GRG"]]]]]
 [:lit [51/16 61/16]]
 [:lit [119/4 -85/2]]
 [:div [:div [:div [:ref "HJMP"]]]]
 [:div [:div [:div [:ref "MK"]]]]
 [:- [:div [:div [:div [:div [:ref "QWSSF"]]]]]]
 [:lit [-9/2 219/16]]
 [:- [:div [:div [:div [:div [:div [:ref "JTHP"]]]]]]]
 [:- [:div [:div [:div [:div [:div [:ref "DWQCPQ"]]]]]]]
 [:lit [51/16 61/16]]
 [:- [:div [:div [:div [:div [:ref "GRG"]]]]]]
 [:div [:div [:ref "HMCPDJ"]]]
 [:- [:div [:ref "CS"]]]
 [:div [:ref "CS"]]]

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
