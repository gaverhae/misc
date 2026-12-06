(ns ^:test-refresh/focus t.day06
  (:require [clojure.core.match :refer [match]]
            [clojure.set :as set]
            [clojure.string :as string]
            [instaparse.core :refer [parser]]
            [t.lib :as lib :refer [->long]]))

(defn parse
  [lines]
  (->> lines
       (map (fn [line]
              (let [[_ from to] (re-matches #"(\d+)-(\d+(,\d+)*)" line)
                    to (string/split to #",")]
                [(->long from) (mapv ->long to)])))
       (reduce (fn [acc [from to]]
                 (reduce (fn [acc t]
                           (-> acc
                               (update from (fnil conj #{}) t)
                               (update t (fnil conj #{}) from)))
                         acc
                         to))
               {})))

(defn part1
  [input]
  (loop [cur input]
    (if (= 1 (count cur))
      (key (first cur))
      (let [contour (->> cur
                         (filter (fn [[from to]] (not= 4 (count to))))
                         (map key)
                         set)]
        (recur (->> (reduce dissoc cur contour)
                    (map (fn [[from to]]
                           [from (set/difference to contour)]))
                    (into {})))))))

(defn contour-path
  [connections]
  (let [first-corner (->> connections
                          (filter (fn [[from to]] (= 2 (count to))))
                          ffirst)]
    (loop [path-so-far [first-corner]]
      (let [pos (peek path-so-far)
            next-pos (->> (connections pos)
                          (remove (fn [p] (= 4 (count (connections p)))))
                          (remove (fn [p] (contains? (set path-so-far) p)))
                          first)]
        (if (nil? next-pos)
          path-so-far
          (recur (conj path-so-far next-pos)))))))

(defn assign-positions
  "Takes a random contour path; assumes the first corner is the top-left, and
  turns clockwise."
  [connections]
  (let [path (contour-path connections)
        corner? (fn [idx] (= 2 (count (connections idx))))
        turn-right {[0 1] [1 0], [1 0] [0 -1], [0 -1] [-1 0], [-1 0] [0 1]}]
    (loop [to-walk path
           [y x] [0 0]
           [dy dx] [-1 0]
           pos->idx {}]
      (if (empty? to-walk)
        pos->idx
        (let [[idx & to-walk] to-walk
              [dy dx] (if (corner? idx)
                        (turn-right [dy dx])
                        [dy dx])]
              (recur to-walk
                     [(+ y dy) (+ x dx)]
                     [dy dx]
                     (assoc pos->idx [y x] idx)))))))

;   (loop [to-check (conj clojure.lang.PersistentQueue/EMPTY [from])]
;     (let [[t to-check] ((juxt peek pop) to-check)
;           pos (peek t)]
;       (if (= to pos)
;         t
;         (recur (reduce conj to-check (->> (connections pos)
;                                           ;; stay on the side
;                                           ;; don't go back
;                                           (map (fn [nxt] (conj t nxt))))))))))
;
; (defn set-coordinates
;   [connections]
;   (let [corners

(defn horiz
  [idx->pos]
  (let [min-x (->> idx->pos
                   (map val)
                   (map second)
                   (apply min))
        max-x (->> idx->pos
                   (map val)
                   (map second)
                   (apply max))
        offset (- max-x min-x)]
    (assert (> max-x min-x))
    (assert (zero? min-x))
    (->> idx->pos
         (map (fn [[idx [y x]]]
                [idx [y (- offset x)]]))
         (into {}))))

(defn vertical
  [idx->pos]
  (let [min-y (->> idx->pos
                   (map val)
                   (map first)
                   (apply min))
        max-y (->> idx->pos
                   (map val)
                   (map first)
                   (apply max))
        offset (- max-y min-y)]
    (assert (> max-y min-y))
    (assert (zero? min-y))
    (->> idx->pos
         (map (fn [[idx [y x]]]
                [idx [(- offset y) x]]))
         (into {}))))

(defn rotate
  [idx->pos]
  (prn [:rot idx->pos])
  (->> idx->pos
       (map (fn [[idx [y x]]]
              [idx [x (- y)]]))
       (into {})))

(defn recenter
  [idx->pos]
  (let [min-x (->> idx->pos
                   (map val)
                   (map second)
                   (apply min))
        min-y (->> idx->pos
                   (map val)
                   (map first)
                   (apply min))]
    (->> idx->pos
         (map (fn [[idx [y x]]]
                [idx [(- y min-y) (- x min-x)]]))
         (into {}))))

(defn translate
  [idx->pos dy dx]
  (->> idx->pos
       (map (fn [[idx [y x]]]
              [idx [(+ y dy) (+ x dx)]]))
       (into {})))

(defn part2
  [connections idx->pos quest]
  (let [contour-positions (assign-positions connections)
        [max-y max-x] (->> contour-positions
                           (map key)
                           sort
                           last)
        filled-in (loop [pos->idx contour-positions
                         y 1]
                    (let [idx->pos (->> pos->idx
                                        (map (fn [[pos idx]] [idx pos]))
                                        (into {}))]
                      (if (= y max-y)
                        idx->pos
                        (recur (->> (range 1 max-x)
                                    (map (fn [x]
                                           (let [idx-above (get pos->idx [(dec y) x])
                                                 possible-values (->> (connections idx-above)
                                                                      (remove idx->pos))]
                                             (assert (= 1 (count possible-values))
                                                     (pr-str [:pv possible-values
                                                              :ip idx->pos
                                                              :pi pos->idx]))
                                             [[y x] (first possible-values)])))
                                    (reduce (fn [acc [pos idx]]
                                              (assert (nil? (acc pos)))
                                              (prn acc pos idx)
                                              (assoc acc pos idx))
                                            pos->idx))
                               (inc y)))))
        possible-maps (->> [filled-in (horiz filled-in) (vertical filled-in)]
                           (mapcat (fn [p]
                                     [p (rotate p) (rotate (rotate p))
                                      (rotate (rotate (rotate p)))]))
                           (map recenter)
                           set)
        [y1 x1] (idx->pos 1)
        [y2 x2] (idx->pos 2)
        [y3 x3] (idx->pos 3)
        correct-orientation (->> possible-maps
                                 (filter (fn [m]
                                           (let [[yy1 xx1] (m 1)
                                                 [yy2 xx2] (m 2)
                                                 [yy3 xx3] (m 3)]
                                             (and (= (- yy2 yy1) (- y2 y1))
                                                  (= (- yy3 yy1) (- y3 y1))
                                                  (= (- yy3 yy2) (- y3 y2))
                                                  (= (- xx2 xx1) (- x2 x1))
                                                  (= (- xx3 xx1) (- x3 x1))
                                                  (= (- xx3 xx2) (- x3 x2)))))))
        oriented (first correct-orientation)
        [yy1 xx1] (oriented 1)
        [yy2 xx2] (oriented 2)
        [yy3 xx3] (oriented 3)
        [dy dx] [(- yy1 y1) (- xx1 x1)]]
    (assert (= (- yy1 y1) (- yy2 y2) (- yy3 y3)))
    (assert (= (- xx1 x1) (- xx2 x2) (- xx3 x3)))
    (assert (= (count possible-maps)
               (count (set possible-maps))))
    (prn (count possible-maps))
    (prn (count (set possible-maps)))
    possible-maps
    correct-orientation
    (get (translate oriented (- dy) (- dx))
         quest))
  #_(assert (->> pos->idx
               (every? (fn [[pos idx]]
                         (not= 4 (count (connections (first idx)))))))
          "Initial positions need to be on sides.")
  #_(assert (let [idx->pos
                [y1 x1] (idx->pos 1)
                [y2 x2] (idx->pos 2)
                [y3 x3] (idx->pos 3)]
            (and (not= y1 y2)
                 (not= x1 x2))))
  #_(prn [:c (connections 1)])
  #_(let [path-1-to-2 (find-path 1 2 connections)
        contour (loop [pos->idx pos->idx]
                  (let [idx->pos (->> pos->idx
                                      (keep (fn [[pos idxs]]
                                              (when (= 1 (count idxs))
                                                [(first idxs) pos])))
                                      (into {}))]))]
    path-1-to-2)
  #_(let [contour (->> connections
                     (filter (fn [[from to]] (not= 4 (count to))))
                     (map key)
                     set)
        corners (->> connections
                     (filter (fn [[from to]] (= 2 (count to))))
                     (map key)
                     set)]
    (loop [pos->idx pos->idx]
      (let [idx->pos (->> pos->idx
                          (keep (fn [[pos idxs]]
                                  (when (= 1 (count idxs))
                                    [(first idxs) pos])))
                          (into {}))]
        (or (get idx->pos quest)
            (>= (count pos->idx) 20)
            (recur (->> pos->idx
                        (mapcat (fn [[[y x] idxs]]
                                  (when-let [options (->> idxs
                                                          (mapcat input)
                                                          (remove idx->pos)
                                                          set)]
                                    (->> [[(inc y) x] [(dec y) x] [y (inc x)] [y (dec x)]]
                                         (remove (fn [p]
                                                   (= 1 (count (pos->idx p)))))
                                         (map (fn [p] [p options]))))))
                        (reduce (fn [acc [pos constraints]]
                                  (prn [:reduce acc pos constraints])
                                  (update acc
                                          pos
                                          (fn [a b] (if-not a b (set/intersection a b)))
                                          constraints))
                                pos->idx))))))))


(lib/check
  [part1 sample] 6
  [part1 puzzle] 1252
  [part2 sample {1 [11 20], 2 [10 22], 3 [12 20]} 7] [12 22]
  [part2 puzzle {1 [47 30], 2 [29 59], 3 [56 35]} 2026] [42 40])
