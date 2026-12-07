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
       (into {})))

(defn resolve-position
  [rules label resolved]
  (if (contains? resolved label)
    [(get resolved label) resolved]
    (if-let [rule (get rules label)]
      (match rule
        [:is-at p] [p (assoc resolved label p)]
        [:is-from b [dy dx]] (let [[[y x] resolved] (resolve-position rules b resolved)]
                               [[(+ y dy) (+ x dx)] resolved])
        [:between b c] (let [[[yb xb] resolved] (resolve-position rules b resolved)
                             [[yc xc] resolved] (resolve-position rules c resolved)]
                         [[(/ (+ yb yc) 2) (/ (+ xb xc) 2)] resolved]))
      (let [irule (->> rules
                       (filter (fn [[l r]]
                                 (match r
                                   [:is-at _] false
                                   [:is-from a _] (= a label)
                                   [:between a b] (or (= a label) (= b label))))))]
        (throw (ex-info "not found" {:label label, :rules irule}))))))

(defn part1
  [input]
  (first (resolve-position input "SHOVEL" {})))

(defn part2
  [input]
  (first (resolve-position input "X" {})))

(lib/check
  [part1 sample] [10185 13797]
  [part1 puzzle] [15794 14080]
  [part2 puzzle] 0)
