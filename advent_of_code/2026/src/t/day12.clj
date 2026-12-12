(ns ^:test-refresh/focus t.day12
  (:require [clojure.core.match :refer [match]]
            [clojure.set :as set]
            [clojure.string :as string]
            [instaparse.core :refer [parser]]
            [t.lib :as lib :refer [->long]]))

(defn parse
  [lines]
  {:rooms (->> lines
               (partition-by #{""})
               (partition-by #{["" ""]})
               (remove #{[["" ""]]})
               (map (fn [[[room] _ rec _ m]]
                      (let [[_ room] (re-matches #"Room \"(.)\":" room)]
                        [room
                         {:recursive (->> rec
                                          (map-indexed (fn [y line]
                                                         (->> line
                                                              (map-indexed (fn [x c]
                                                                             [[y x] (str c)])))))
                                          (apply concat)
                                          (into {}))
                          :mundane (->> m
                                        (map-indexed (fn [y line]
                                                       (->> line
                                                            (map-indexed (fn [x c]
                                                                           [[y x] (str c)])))))
                                        (apply concat)
                                        (into {}))}])))
               (into {}))
   :size (->> lines rest rest first count)})

(defn expand
  [rooms ^long size]
  (fn [room rec [y x]]
    (if (= rec 0)
      (get-in rooms [room :mundane [y x]])
      (let [d (loop [rec (long rec) d 1]
                (if (zero? rec)
                  d
                  (recur (unchecked-dec rec)
                         (unchecked-multiply d size))))
            room-pos [(quot y d) (quot x d)]
            pos-in-room [(rem y d) (rem x d)]]
        (recur (get-in rooms [room :recursive room-pos])
               (dec rec)
               pos-in-room)))))

#_(defn part1
  [{:keys [rooms size]} rec]
  (let [total-size (reduce * size (repeat rec size))
        expand (expand rooms size)
        entry-points (->> (range total-size)
                          (filter (fn [y] (= (expand "T" rec [y 0]) ".")))
                          (map (fn [y] [y 0])))]
    (lib/a-star-search
      :init
      (fn [state]
        (and (not= :init state)
             (= (second state) (dec total-size))))
      (fn [[state cost]]
        (if (= state :init)
          (->> entry-points (map (fn [state] [state 0])))
          (->> [[1 0] [-1 0] [0 1] [0 -1]]
               (keep (fn [[dy dx]]
                       (let [y (+ (first state) dy) x (+ (second state) dx)]
                         (when (= (expand "T" rec [y x]) ".")
                           [[y x] (inc cost)])))))))
      (fn [state]
        (if (= :init state)
          0
          (- (dec total-size) (second state)))))))

(defn part1
  [{:keys [rooms size]} rec]
  (assert (->> (vals rooms)
               (map :mundane)
               (every? (fn [m]
                         (every? (fn [[p c]] (= c (get m p)))
                                 (for [y (range size)
                                       x (range size)
                                       :when (or (zero? x) (zero? y)
                                                 (= (dec size) x) (= (dec size) y))]
                                   [[y x] (if (or (= x (quot size 2))
                                                  (= y (quot size 2)))
                                            "." "#")]))))))
  nil)

(defn part2
  [input]
  input)

(lib/check
  #_#_[part1 sample 1] 40
  [part1 sample 7] 19472200
  [part1 puzzle 1] 0
  #_#_[part2 sample] 0
  #_#_[part2 puzzle] 0)
