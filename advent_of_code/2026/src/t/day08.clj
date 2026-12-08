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

(defn part1
  [{:keys [seed start length]}]
  (let [end (+ start length)]
    (loop [seed seed
           p 1]
      (prn [p seed])
      (if (> (count seed) end)
        (subs seed (dec start) (dec end))
        (recur (str seed (apply str (reverse (subs seed (dec p) (dec (* 2 p))))))
               (inc p))))))


(defn part2
  [input]
  input)

(lib/check
  [part1 sample] "dceacbed"
  [part1 puzzle] "sjgdckfjgdpsdcsj"
  #_#_[part2 sample] 0
  #_#_[part2 puzzle] 0)
