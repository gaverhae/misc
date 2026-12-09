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
  (let [open-left? #{"7" "J"}
        open-down? #{"7" "F"}
        open-up? #{"J" "L"}
        open-right? #{"F" "L"}
        blocked? (fn [t] (or (= t nil) (= t "#")))
        unset? (fn [t] (= t "."))
        known? (fn [t] (and (not= t nil) (not= t ".")))]
    (loop [board board]
      (let [new-board (->> (for [y (range h)
                                 x (range w)
                                 :let [p [y x]
                                       e (get board p)
                                       left (get board [y (dec x)] "#")
                                       right (get board [y (inc x)] "#")
                                       up (get board [(dec y) x] "#")
                                       down (get board [(inc y) x] "#")]]
                             [p (if (known? e)
                                  e
                                  (match [left up right down]
                                    [(:or "L" "F" "-") (:or "7" "F" "|") _ _] "J"
                                    [(:or "L" "F" "-") _ (:or "J" "7" "-") _] "-"
                                    [(:or "L" "F" "-") _ _ (:or "J" "L" "|")] "7"
                                    [_ (:or "7" "F" "|") (:or "J" "7" "-") _] "L"
                                    [_ (:or "7" "F" "|") _ (:or "J" "L" "|")] "|"
                                    [_ _ (:or "J" "7" "-") (:or "J" "L" "|")] "F"

                                    ["#" "#" _ _] "F"
                                    ["#" _ "#" _] "|"
                                    ["#" _ _ "#"] "L"
                                    [_ "#" "#" _] "7"
                                    [_ "#" _ "#"] "-"
                                    [_ _ "#" "#"] "J"
                                    [_ _ _ _] e))])
                           (into {}))]
        (if (= board new-board)
          board
          (recur new-board))))))

(comment
                                      (and (open-rights? left) (open-left? right)) "-"
                                      (and (open-right? left) (open-down? up)) "J"
                                      (and (open-right? left) (open-up? down)) "7"
                                      (and (open-up? down) (open-down? up)) "|"
                                      (and (open-down? up) (open-left? right)) "L"
                                      (and (open-up? down) (open-left? right)) "F"

                                      (and (blocked? top) (blocked? left) (open-left? right) (unset? down)) "F"
                                      (and (blocked? top) (blocked? left) (open-up? down) (unset? right)) "F"
                                      (and (blocked? top) (blocked? left) (open-left? right) (unset? down)) "F"
                                      (and (blocked? top) (blocked? left) (open-left? right) (unset? down)) "F"
                                      (and (blocked? top) (blocked? left) (open-left? right) (unset? down)) "F"
                                      (and (blocked? top) (blocked? left) (open-left? right) (unset? down)) "F"
                                      )







(defn part1
  [input]
  (->> (complete input) sort))

(defn part2
  [input]
  input)

(lib/check
  [part1 sample] 290521
  #_#_[part1 ["F-7"
          "|#|"
          "L-J"]] 50104
  #_#_[part1 [".........."
          ".|.F..|..."
          "..|....-.."
          "...L.F-..J"
          "L...#...-."
          ".....-...|"
          "..7#L..|.."
          "|........."
          "..||..-.-."
          ".........."]] 1853455
  #_#_[part1 ["F7F-.....7"
          "|||F..|L.."
          "..||FJL-.."
          "...LJF-..J"
          "L..7#L..-7"
          "F..JF-.F7|"
          "|F7#L..|||"
          "|||F...JLJ"
          "||||..---7"
          "LJLJL----J"]] 1853455
  #_#_[part1 puzzle] 0
  #_#_[part2 sample] 0
  #_#_[part2 puzzle] 0)
