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
  [rooms size room rec pos]
  (loop [room room
         [y x] pos
         rec rec]
    (if (= rec 1)
      (get-in rooms [room :mundane [y x]])
      (let [room-pos [(quot y size) (quot x size)]
            pos-in-room [(rem y size) (rem x size)]]
        (recur (get-in rooms [room :recursive room-pos])
               pos-in-room
               (dec rec))))))

(defn part1
  [{:keys [rooms size]} rec]
  (let [total-size (reduce * 1 (repeat rec size))
        entry-points (->> (range total-size)
                          (filter (fn [y] (= (expand rooms size "T" rec [y 0]) ".")))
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
                         (when (= (expand rooms size "T" rec [y x]) ".")
                           [[y x] (inc cost)])))))))
      (fn [state]
        (if (= :init state)
          0
          (- (dec total-size) (second state)))))))

(defn part2
  [input]
  input)

(lib/check
  [part1 sample 2] 40
  #_#_[part1 sample 8] 19472200
  #_#_[part1 puzzle] 0
  #_#_[part2 sample] 0
  #_#_[part2 puzzle] 0)
