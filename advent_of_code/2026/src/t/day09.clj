(ns ^:test-refresh/focus t.day09
  (:require [clojure.core.match :refer [match]]
            [clojure.set :as set]
            [clojure.string :as string]
            [instaparse.core :refer [parser]]
            [t.lib :as lib :refer [->long]]))

(defn parse
  [lines]
  {:board (->> lines
               (map-indexed (fn [y line]
                              (->> line
                                   (map-indexed (fn [x c]
                                                  [[y x] (str c)])))))
               (apply concat)
               (into {}))
   :h (count lines)
   :w (count (first lines))})

(defn complete
  [{:keys [board h w]}]
  (let [open-left? #{"7" "J" "-"}
        open-down? #{"7" "F" "|"}
        open-up? #{"J" "L" "|"}
        open-right? #{"F" "L" "-"}
        unset? (fn [t] (= t "."))
        open? (fn [v open-dir?] (cond (unset? v) :unset
                                        (open-dir? v) :open
                                        :else :closed))]
    (loop [board board]
      (let [new-board (->> (for [y (range h)
                                 x (range w)
                                 :let [p [y x]
                                       e (get board p)
                                       left (open? (get board [y (dec x)] "#") open-right?)
                                       right (open? (get board [y (inc x)] "#") open-left?)
                                       up (open? (get board [(dec y) x] "#") open-down?)
                                       down (open? (get board [(inc y) x] "#") open-up?)]]
                             [p (if (unset? e)
                                  (match [left up right down]
                                    [:open :open _ _] "J"
                                    [:open _ :open _] "-"
                                    [:open _ _ :open] "7"
                                    [_ :open :open _] "L"
                                    [_ :open _ :open] "|"
                                    [_ _ :open :open] "F"

                                    [:closed :closed _ _] "F"
                                    [:closed _ :closed _] "|"
                                    [:closed _ _ :closed] "L"
                                    [_ :closed :closed _] "7"
                                    [_ :closed _ :closed] "-"
                                    [_ _ :closed :closed] "J"

                                    [_ _ _ _] e)
                                  e)])
                           (into {}))]
        (if (= board new-board)
          board
          (recur new-board))))))

(defn part1
  [input]
  (->> (complete input)
       (remove (fn [[_ c]] (contains? #{"#" "."} c)))
       (map (fn [[[y x] c]]
              (let [v ({"|" 2, "-" 3, "F" 5, "7" 7, "L" 11, "J" 13} c)]
                (* v (+ 1 y (* 1000 x))))))
       (reduce + 0)))

(defn part2
  [input]
  input)

(lib/check
  [part1 sample] 290521
  [part1 ["F-7"
          "|#|"
          "L-J"]] 50104
  [part1 [".........."
          ".|.F..|..."
          "..|....-.."
          "...L.F-..J"
          "L...#...-."
          ".....-...|"
          "..7#L..|.."
          "|........."
          "..||..-.-."
          ".........."]] 1853455
  [part1 ["F7F-.....7"
          "|||F..|L.."
          "..||FJL-.."
          "...LJF-..J"
          "L..7#L..-7"
          "F..JF-.F7|"
          "|F7#L..|||"
          "|||F...JLJ"
          "||||..---7"
          "LJLJL----J"]] 1853455
  [part1 puzzle] 7972978718
  #_#_[part2 sample] 0
  #_#_[part2 puzzle] 0)
