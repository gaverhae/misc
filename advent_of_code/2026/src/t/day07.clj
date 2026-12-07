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
  (->> lines
       (map (fn [line]
              (match (second (p line))
                [:is-at [:name a] [:num y] [:num x]]
                #_=> [a [:is-at [(->long y) (->long x)]]]
                [:is-from [:name a] [:num dy] [:num dx] [:name b]]
                #_=> [a [:is-from b [(->long dy) (->long dx)]]]
                [:between [:name a] [:name b] [:name c]]
                #_=> [a [:between b c]])))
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
                         [b [:minus n a]]])))
       (reduce (fn [acc [a r]]
                 (update acc a (fnil conj #{}) r))
               {})))

(defn resolve-position
  [rules label]
  (loop [resolved {}
         to-expand (conj clojure.lang.PersistentQueue/EMPTY [:find label])
         seen? #{}]
    (prn [:resolved (count resolved) :to-expand (count to-expand)])
    (let [t (peek to-expand)]
      (prn [:t t (boolean (seen? t))]))
    (cond
      (contains? resolved label) (get resolved label)
      (empty? to-expand) :error
      (seen? (peek to-expand)) (recur resolved
                                      (pop to-expand)
                                      seen?)
      (contains? resolved (-> to-expand peek second)) (recur resolved
                                                             (pop to-expand)
                                                             (conj seen? (peek to-expand)))
      :else
      (let [[t to-expand] ((juxt peek pop) to-expand)]
        (match t
          [:find a]
          #_=> (recur resolved
                      (->> (get rules a)
                           (map (fn [r] [:rule a r]))
                           (reduce conj to-expand))
                      (conj seen? t))
          [:rule a [:is-at p]]
          #_=> (recur (assoc resolved a p)
                      to-expand
                      (conj seen? t))
          [:rule a [:is-from b [dy dx]]]
          #_=> (if (contains? resolved b)
                 (let [[y x] (get resolved b)]
                   (recur (assoc resolved a [(+ y dy) (+ x dx)])
                          to-expand
                          (conj seen? t)))
                 (recur resolved
                        (conj to-expand [:find b] t)
                        seen?))

          [:rule n [:between a b]]
          #_=> (if (and (contains? resolved a)
                        (contains? resolved b))
                 (let [[ya xa] (resolved a)
                       [yb xb] (resolved b)]
                   (recur (assoc resolved n [(/ (+ ya yb) 2) (/ (+ xa xb) 2)])
                          to-expand
                          (conj seen? t)))
                 (recur resolved
                        (conj to-expand [:find a] [:find b] t)
                        seen?))
          [:rule b [:minus n a]]
          #_=> (if (and (contains? resolved n)
                        (contains? resolved a))
                 (let [[ya xa] (resolved a)
                       [yn xn] (resolved n)]
                   (recur (assoc resolved b [(- (* 2 yn) ya) (- (* 2 xn) xa)])
                          to-expand
                          (conj seen? t)))
                 (recur resolved
                        (conj to-expand [:find a] [:find n] t)
                        seen?)))))))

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
