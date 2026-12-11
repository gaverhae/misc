(ns ^:test-refresh/focus t.day11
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

(defn part1
  [input]
  input)

(defn part2
  [input]
  input)

(lib/check
  [part1 sample] 0
  #_#_[part1 puzzle] 0
  #_#_[part2 sample] 0
  #_#_[part2 puzzle] 0)
