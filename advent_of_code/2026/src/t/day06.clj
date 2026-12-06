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

(defn part2
  [connections idx->pos quest]
  (prn [:c (count (connections 1)) (count (connections 2)) (count (connections 3))])
  (contour-path connections)
  #_(assert (->> pos->idx
               (every? (fn [[pos idx]]
                         (not= 4 (count (connections (first idx)))))))
          "Initial positions need to be on sides.")
  #_(assert (let [idx->pos (->> pos->idx
                              (keep (fn [[pos idxs]]
                                      (when (= 1 (count idxs))
                                        [(first idxs) pos])))
                              (into {}))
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
  [part2 puzzle {1 [47 30], 2 [29 59], 3 [56 35]} 2026] 0)
