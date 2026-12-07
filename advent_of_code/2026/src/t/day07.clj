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
           (match form
             [:+ a [:lit [0 0]]] a
             [:+ [:lit [0 0]] a] a
             [:- a [:lit [0 0]]] a
             [:- [:lit [0 0]] a] a
             [:+ [:lit a] [:lit b]] [:lit (v + a b)]
             [:+ [:+ [:ref r] [:lit a]] [:lit b]] [:+ [:ref r] [:lit (v + a b)]]
             [:= [:+ lhs [:lit x]] [:+ rhs [:lit y]]] [:= lhs [:+ rhs [:- [:lit y] [:lit x]]]]
             [:div [:lit [y x]]] [:lit [(/ y 2) (/ x 2)]]
             [:= lhs [:+ [:ref r] rhs]] [:= [:ref r] [:- lhs rhs]]
             [:= lhs [:+ rhs [:ref r]]] [:= [:ref r] [:- lhs rhs]]
             [:= [:div a] [:div b]] [:= a b]
             [:= [:+ [:div a] [:div b]] [:+ [:div c] [:div d]]] [:= [:+ a b] [:+ c d]]
             [:= [:+ [:ref r] lhs] rhs] [:= [:ref r] [:- rhs lhs]]
             [:div [:+ a b]] [:+ [:div a] [:div b]]
             [:- [:+ [:ref r] [:lit a]] [:lit b]] [:+ [:ref r] [:lit (v - a b)]]
             [:= [:+ [:div [:ref r1]] [:div [:ref r2]]] a] [:= [:ref r1] [:mult [:- a [:div [:ref r2]]]]]
             [:= a [:+ [:div [:ref r1]] [:div [:ref r2]]]] [:= [:ref r1] [:mult [:- a [:div [:ref r1]]]]]
             [:div [:mult a]] a



             _ form)))))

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
              (prn [:expr expr]))
            (recur (conj exprs (simplify-expr expr))
                   last-expr))))))

  #_(let [set-value? (fn [e]
                     (match e
                       [:= [:ref x] [:lit v]] [x v]
                       _ nil))
        step (fn [exprs m]
               (let [m (->> exprs
                            (keep set-value?)
                            (reduce (fn [acc [k v]] (assoc acc k v)) m))
                     exprs (->> exprs
                                (remove set-value?)
                                (map (fn [e]
                                       (->> e
                                            (postwalk
                                              (fn [c]
                                                (match c
                                                  [:ref v] (if (contains? m v)
                                                             [:lit (get m v)]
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
                                                  _ #_=> c))))))
                                (map (fn [e]
                                       (->> e
                                            (postwalk
                                              (fn [c]
                                                (match c
                                                  [:= [:lit a] [:+ [:ref r] [:lit b]]]
                                                  #_=> [:= [:ref r] [:- [:lit a] [:lit b]]]
                                                  _ #_=> c))))))
                                (map (fn [e]
                                       (->> e
                                            (postwalk
                                              (fn [c]
                                                (match c
                                                  [:- [:lit [ya xa]] [:lit [yb xb]]]
                                                  #_=> [:lit [(- ya yb) (- xa xb)]]
                                                  _ #_=> c))))))
                                (map (fn [e]
                                       (->> e
                                            (postwalk
                                              (fn [c]
                                                (match c
                                                  [:= [:lit a] [:div [:+ [:ref r] [:lit b]]]]
                                                  #_=> [:= [:ref r] [:- [:mult [:lit a]] [:lit b]]]
                                                  _ #_=> c))))))
                                (map (fn [e]
                                       (->> e
                                            (postwalk
                                              (fn [c]
                                                (match c
												  [:= [:lit a] [:div [:+ [:lit b] [:ref r]]]]
                                                  #_=> [:= [:ref r] [:- [:mult [:lit a]] [:lit b]]]
                                                  _ #_=> c))))))
                                (map (fn [e]
                                       (->> e
                                            (postwalk
                                              (fn [c]
                                                (match c
                                                  [:mult [:lit [y x]]]
                                                  #_=> [:lit [(* 2 y) (* 2 x)]]
                                                  _ #_=> c))))))
                                (map (fn [e]
                                       (->> e
                                            (postwalk
                                              (fn [c]
                                                (match c
                                                  [:= lhs [:+ [:ref r] rhs]] #_=> [:= [:ref r] [:- lhs rhs]]
                                                  [:+ [:+ a [:lit b]] [:lit d]] #_=> [:+ a [:+ [:lit b] [:lit d]]]
                                                  [:= [:lit x] [:div d]] #_=> [:= [:mult [:lit x]] d]
                                                  [:= [:lit x] [:- [:ref r] [:lit y]]] #_=> [:= [:ref r] [:+ [:lit x] [:lit y]]]
                                                  [:= a [:- [:ref r] [:lit x]]] #_=> [:= [:ref r] [:+ [:lit x] a]]
                                                  [:+ [:lit x] [:+ [:lit y] a]] #_=> [:+ [:+ [:lit x] [:lit y]] a]
                                                  [:= a [:+ [:lit x] [:ref r]]] #_=> [:= [:ref r] [:- a [:lit x]]]
                                                  _ #_=> c))))))
                                )]
                 [exprs m]))
        gaussian-step (fn [exprs]
                        (let [to-replace (->> exprs
                                              (remove (fn [r] (and (= [:= [:ref label]] (take 2 r)))))
                                              (filter (fn [r] (and (= := (first r))
                                                                   (= :ref (first (second r))))))
                                              first)]
                          (if to-replace
                            (match to-replace
                              [:= [:ref x] expr] (->> exprs
                                                      (remove #{to-replace})
                                                      (map (fn [e]
                                                             (->> e
                                                                  (postwalk
                                                                    (fn [c]
                                                                      (match c
                                                                        [:ref x] expr
                                                                        _ c))))))))
                            exprs)))]
    (loop [old nil
           [exprs m] [exprs {}]]
      (prn [:exprs exprs])
      (prn [:r m])
      (if (contains? m label)
        (get m label)
        (if (= old exprs)
          (let [exprs (gaussian-step exprs)]
            (if (= exprs old)
              :error
              (recur exprs (step exprs m))))
          (recur exprs (step exprs m))))))

(defn part1
  [input]
  (solve input "SHOVEL"))

(defn part2
  [input]
  (solve input "X"))

(lib/check
  [part1 sample] [10185 13797]
  [part1 puzzle] [15794 14080]
  #_#_[part2 puzzle] 0)
