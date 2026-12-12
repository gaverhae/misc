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

(defn only-four-entries
  [size]
  (fn [m]
    (every? (fn [[p c]] (= c (get m p)))
            (for [y (range size)
                  x (range size)
                  :when (or (zero? x) (zero? y)
                            (= (dec size) x) (= (dec size) y))]
              [[y x] (if (or (= x (quot size 2))
                             (= y (quot size 2)))
                       "." "#")]))))

(defn shortest-path
  [room entry exit]
  (let [res (loop [to-check [[0 entry]]
         seen? #{entry}]
    (if (empty? to-check)
      :error
      (let [[[cost p] & to-check] to-check]
        (if (= p exit)
          cost
          (recur (->> (room p)
                      (keep (fn [[added-cost new-p]]
                              (when (not (seen? new-p))
                                [(+ cost added-cost) new-p])))
                      (concat to-check)
                      (sort-by first))
                 (conj seen? p))))))]
  (prn [:shortest-path entry exit res])
  res))

(defn shortest-paths
  [room]
  (prn [:room (sort room)])
  (let [max-p (->> room (map (fn [[[y x] _]] (max y x))) (apply max) inc)]
    (prn [:max-p max-p])
    (->> (for [entry-y (range max-p)
               entry-x (range max-p)
               :when (or (zero? entry-y) (zero? entry-x)
                         (= (dec max-p) entry-y) (= (dec max-p) entry-x))
               :let [entry [entry-y entry-x]]
               :when (seq (get room entry))
               exit-y (range max-p)
               exit-x (range max-p)
               :when (or (zero? exit-y) (zero? exit-x)
                         (= (dec max-p) exit-y) (= (dec max-p) exit-x))
               :let [exit [exit-y exit-x]]
               :when (seq (get room exit))
               :when (not= entry exit)
               :let [cost (shortest-path room entry exit)]
               :when (not= :error cost)]
           [entry [cost exit]])
         (reduce (fn [acc [entry exit]]
                   (update acc entry (fnil conj #{}) exit))
                 {}))))

(defn part1
  [{:keys [rooms size]}]
  (assert (->> (vals rooms) (map :mundane) (every? (only-four-entries size))))
  (let [rooms-0 (->> rooms
                     (map (fn [[letter {:keys [mundane]}]]
                            [letter
                             (->> mundane
                                  (filter (fn [[[y x] c]] (= c ".")))
                                  (map (fn [[[y x] c]]
                                         [[y x] (->> [[1 0] [0 1] [-1 0] [0 -1]]
                                                     (map (fn [[dy dx]]
                                                            [(+ y dy) (+ x dx)]))
                                                     (filter (fn [p] (= (get mundane p ".") ".")))
                                                     (map (fn [p] [1 p])))]))
                                  (into {}))]))
                     (into {}))
        _ (prn [:room-0-pre (sort (get rooms-0 "T"))])
        rooms-0 (->> rooms-0
                     (map (fn [[letter room]]
                            [letter (shortest-paths room)]))
                     (into {}))
        _ (prn [:room-0-post (sort (get rooms-0 "T"))])
        rooms-1 (->> rooms
                     (map (fn [[letter {:keys [recursive]}]]
                            [letter
                             (->> recursive
                                  (mapcat (fn [[[y0 x0] submap]]
                                            (->> (get rooms-0 submap)
                                                 (map (fn [[[y1 x1] steps]]
                                                        [[(+ y1 (* size y0))
                                                          (+ x1 (* size x0))]
                                                         (->> steps
                                                              (map (fn [[cost [y1 x1]]]
                                                                     [(inc cost)
                                                                      [(+ (* size y0) (cond-> y1
                                                                                        (= (dec size) y1) inc
                                                                                        (zero? y1) dec))
                                                                       (+ (* size x0) (cond-> x1
                                                                                        (= (dec size) x1) inc
                                                                                        (zero? x1) dec))]]))
                                                              (into #{}))])))))
                                  (into {}))]))
                     (into {}))
        rooms-2 (->> rooms-1
                     (map (fn [[letter room]]
                            [letter (shortest-paths room)]))
                     (into {}))]
    (prn [:T (sort (get rooms-1 "T"))])
    #_rooms-1
    rooms-2
    #_(->> rooms-2 (map (fn [[letter t]] [letter (keys t)])))))




(defn part2
  [input]
  input)

(lib/check
  [part1 sample] 40
  #_#_[part1 sample 7] 19472200
  #_#_[part1 puzzle 1] 0
  #_#_[part2 sample] 0
  #_#_[part2 puzzle] 0)
