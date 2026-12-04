(ns ^:test-refresh/focus t.day03
  (:require [clojure.core.match :refer [match]]
            [clojure.set :as set]
            [clojure.string :as string]
            [instaparse.core :refer [parser]]
            [t.lib :as lib :refer [->long]]))

(defn parse
  [lines]
  {:h (count lines)
   :w (count (first lines))
   :occupied? (->> lines
                   (map-indexed (fn [y line]
                                  (->> line
                                       (keep-indexed (fn [x cell]
                                                       (when (= cell \#)
                                                         [y x]))))))
                   (apply concat)
                   set)})

(defn solve
  [{:keys [h w occupied?]} & [{:keys [allow-rotations?]}]]
  (->> (for [p0 occupied?
             p1 occupied?
             :when (not= p0 p1)
             :let [[y0 x0] p0
                   [y1 x1] p1
                   dy (- y1 y0)
                   dx (- x1 x0)
                   p2 [(+ y0 dy dx) (+ x0 dx (- dy))]
                   p3 [(+ y0 dx) (- x0 dy)]]
             :when (and (or allow-rotations?
                            (zero? dx)
                            (zero? dy))
                        (occupied? p2)
                        (occupied? p3))]
         (set [p0 p1 p2 p3]))
       set
       count))

(defn part1
  [input]
  (solve input))

(defn part2
  [input]
  (solve input {:allow-rotations? true}))

(lib/check
  [part1 sample] 5
  [part1 ["#...#"
          "....."
          "....."
          "....."
          "#...#"]] 1
  [part1 [".#..#"
          "....."
          "....."
          ".#..#"]] 1
  [part1 ["....."
          "....."
          "....."
          ".##.."
          ".##.."]] 1
  [part1 ["....."
          "#.###"
          ".##.#"
          "##.##"
          ".#.#."
          ".##.#"]] 1
  [part1 ["#..#"
          ".##."
          ".##."
          "#..#"]] 2
  [part1 ["#...#"
          "....."
          "..#.#"
          "....."
          "#.#.#"]] 2
  [part1 ["#...#.."
          "......."
          "..#...#"
          "......."
          "#...#.."
          "......."
          "..#...#"]] 2
  [part1 [".##.."
          ".##.#"
          "....."
          "#.##."
          "..##."]] 2
  [part1 ["#####"
          "#####"
          "#####"
          "#####"
          "#####"]] 30
  [part1 puzzle] 325

  [part2 ["#...#"
          "....."
          "....."
          "....."
          "#...#"]] 1
  [part2 [".#..."
          "....#"
          "....."
          "#...."
          "...#."]] 1
  [part2 ["..#.."
          "....."
          "#...#"
          "....."
          "..#.."]] 1
  [part2 ["....#.."
          "......."
          "#......"
          "......."
          "......#"
          "......."
          "..#...."]] 1
  [part2 ["#..#..#"
          "......."
          "......."
          "#..#..#"
          "......."
          "......."
          "#..#..#"]] 6
  [part2 ["..#...."
          "....#.."
          ".#....#"
          "...#..."
          "#....#."
          "..#...."
          "....#.."]] 6
  [part2 ["#.###"
          ".##.#"
          "##.##"
          ".#.#."
          ".##.#"]] 5
  [part2 ["#######"
          "#######"
          "#######"
          "#######"
          "#######"
          "#######"
          "#######"]] 196
  [part2 puzzle] 1252)
