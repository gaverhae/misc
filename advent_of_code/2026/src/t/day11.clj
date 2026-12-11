(ns t.day11
  (:require [clojure.core.match :refer [match]]
            [clojure.set :as set]
            [clojure.string :as string]
            [instaparse.core :refer [parser]]
            [t.lib :as lib :refer [->long]]))

(def parse-line
  (parser
    "S := <'acc = '> (plus | minus) (<' '> if)?
     plus = <'acc + '> num
     minus = num <' - acc'>
     num = #'-?\\d+'
     if = <'if acc '> op <' '> num
     <op> = '<' | '>'"))


(defn parse
  [lines]
  (->> lines
       (map parse-line)
       (map (fn [v]
              (match v
                [:S [op [:num n1]]]
                #_=> [op (->long n1)]
                [:S [op [:num n1]] [:if cmp [:num n2]]]
                #_=> [:if [(keyword cmp) (->long n2)]
                      [op (->long n1)]])))))

(defn apply-op
  [acc code]
  (match code
    [op n] (({:plus +, :minus -} op) n acc)
    [:if [cmp n1] [op n2]] (if (({:< <, :> >} cmp) acc n1)
                             (({:plus +, :minus -} op) n2 acc)
                             acc)))

(defn part1
  [ops]
  (reduce apply-op 2026 ops))

(defn unapply-op
  [acc code]
  (match code
    [:plus n] [(- acc n)]
    [:minus n] [(- n acc)]
    [:if _ [:plus n]] [(- acc n) acc]
    [:if _ [:minus n]] [(- n acc) acc]))

(defn part2
  [input]
  (let [candidates (reduce (fn [acc code]
                             (->> acc
                                  (mapcat (fn [acc] (unapply-op acc code)))
                                  set))
                           [2026]
                           (reverse input))]
    (->> candidates
         (filter (fn [s] (= 2026 (reduce apply-op s input))))
         count)))

(lib/check
  [part1 sample] 3545
  [part1 puzzle] 1997740
  [part2 sample] 40
  #_#_[part2 puzzle] 0)
