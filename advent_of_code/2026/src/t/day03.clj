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

(defn part1
  [{:keys [h w occupied? trees]}]
  (loop [to-check trees
         count-so-far 0]
    (if (empty? to-check)
      count-so-far
      (let [[[y0 x0] & to-check] to-check]
        (recur to-check
               (+ count-so-far
                  (count (for [d (range 1 (- w x0))
                               :when (and (occupied? [(+ d y0)      x0])
                                          (occupied? [     y0  (+ d x0)])
                                          (occupied? [(+ d y0) (+ d x0)]))]
                           1))))))))

(defn all-aligned-squares
  [h w]
  (for [x0 (range w)
        y0 (range h)
        d (range 1 (- w x0))]
    [[(+ d y0) (+ d x0)]
     [     y0  (+ d x0)]
     [(+ d y0)      x0 ]
     [     y0       x0]]))

(defn all-non-aligned-squares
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
  [{:keys [h w occupied? trees]}]
  (->> (concat (all-non-aligned-squares h w)
               (all-aligned-squares h w))
       (filter #(every? occupied? %))
       count))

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
