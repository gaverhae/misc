(ns ^:test-refresh/focus t.day08
  (:require [clojure.core.match :refer [match]]
            [clojure.set :as set]
            [clojure.string :as string]
            [instaparse.core :refer [parser]]
            [t.lib :as lib :refer [->long]]))

(defn parse
  [[seed start length]]
  (let [[_ seed] (re-matches #"Seed: (.*)" seed)
        [_ start] (re-matches #"Password start: (.*)" start)
        start (->long start)
        [_ length] (re-matches #"Password length: (.*)" length)
        length (->long length)]
    {:seed seed, :start start, :length length}))

(defn triangular-numbers
  []
  (->> (range)
       rest
       (map (fn [n] (/ (* n (inc n)) 2)))))

(defn go-back
  [n]
  (loop [ts (triangular-numbers)
         i 2]
    (let [[t1 t2] ts]
      (if (<= t1 n t2)
        (+ i (- t2 n))
        (recur (rest ts)
               (inc i))))))

(defn part1
  [{:keys [seed start length]}]
  (let [start (- start (count seed))
        end (+ start length)
        first-100 (loop [cur seed
                         p 1]
                    (if (> (count cur) (+ 200 (count seed)))
                      (subs cur (count seed) (+ 101 (count seed)))
                      (recur (str cur (apply str (reverse (subs cur (dec p) (dec (* 2 p))))))
                             (inc p))))]
    (->> (range start end)
         (map (fn [p]
                (loop [p p]
                  (if (<= 1 p 100)
                    (get first-100 (dec p))
                    (recur (go-back p))))))
         (apply str))))

(defn part2
  [input]
  (part1 (update input :start + 100000000000000)))

(lib/check
  [part1 sample] "dceacbed"
  [part1 puzzle] "sjgdckfjgdpsdcsj"
  #_#_[part2 puzzle] 0)
