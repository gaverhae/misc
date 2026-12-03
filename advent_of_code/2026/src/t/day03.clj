(ns ^:test-refresh/focus t.day03
  (:require [clojure.core.match :refer [match]]
            [clojure.set :as set]
            [clojure.string :as string]
            [instaparse.core :refer [parser]]
            [t.lib :as lib :refer [->long]]))

(defn parse
  [lines]
  (let [ps (->> lines
                (map-indexed (fn [y line]
                               (->> line
                                    (keep-indexed (fn [x cell]
                                                    (when (= cell \#)
                                                      [y x]))))))
                (apply concat))]
    {:h (count lines)
     :w (count (first lines))
     :occupied? (set ps)
     :trees ps}))

(defn solve
  [{:keys [h w occupied?]} & fns]
  (->> fns
       (mapcat (fn [f] (f h w)))
       (filter #(every? occupied? %))
       count))

(defn aligned-squares
  [h w]
  (for [x0 (range w)
        y0 (range h)
        d (range 1 (- w x0))]
    [[(+ d y0) (+ d x0)]
     [     y0  (+ d x0)]
     [(+ d y0)      x0 ]
     [     y0       x0]]))

(defn part1
  [input]
  (solve input aligned-squares))

(defn non-aligned-squares
  [h w]
  (->> (for [x0 (range w)
             y0 (range h)
             dx (range 1 (- w x0))
             dy (range 1 (- h y0))]
         [[y0 x0]
          [(+ y0 dy) (+ x0 dx)]
          [(+ y0 dy dx) (+ x0 dx (- dy))]
          [(+ y0 dy dx (- dy)) (+ x0 dx (- dy) (- dx))]
          [(+ y0 dy dx (- dy) (- dx)) (+ x0 dx (- dy) (- dx) dy)]])))

(defn part2
  [input]
  (solve input aligned-squares non-aligned-squares))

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
