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
         i 1]
    (let [[t] ts]
      (if (>= t n)
        (+ i (- t n))
        (recur (rest ts)
               (inc i))))))

(defn part1
  [{:keys [seed start length]}]
  (let [end (+ start length)
        p-length 10000
        padded (loop [seed seed
                      p 1]
                 (if (> (count seed) p-length)
                   seed
                   (recur (str seed (apply str (reverse (subs seed (dec p) (dec (* 2 p))))))
                          (inc p))))]
    (->> (range start end)
         (map (fn [p]
                (let [p (loop [prev Long/MAX_VALUE
                               p (- p (dec (count seed)))]
                          (prn [:prev prev :p p])
                          (if (>= p prev)
                            prev
                            (recur p (go-back p))))]
                  (get padded (dec p)))))
         (apply str))))

(defn part2
  [input]
  (part1 (update input :start + 100000000000000)))

(lib/check
  [part1 sample] "dceacbed"
  #_#_[part1 puzzle] "sjgdckfjgdpsdcsj"
  #_#_[part2 sample] "edebcaac"
  #_#_[part2 puzzle] "fjjscdpskfdgjscp")
