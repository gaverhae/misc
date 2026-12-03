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

(defn part2
  [input]
  input)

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
  #_#_[part2 puzzle] 0)
