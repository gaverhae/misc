(ns t.day09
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
               (remove (fn [[p c]] (= c "#")))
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
                                       e (get board p "#")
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

(defn close-loop
  [board h w]
  (let [board (->> board
                   (map (fn [[p c]] [p (if (= "." c)
                                         #{"-" "L" "J" "F" "7" "|"}
                                         #{c})]))
                   (into {}))
        open-left? #{"7" "J" "-"}
        open-down? #{"7" "F" "|"}
        open-up? #{"J" "L" "|"}
        open-right? #{"F" "L" "-"}
        status? (fn [v open-dir?] (cond (set/subset? v open-dir?) :open
                                        (empty? (set/intersection v open-dir?)) :closed
                                        :else :unknown))]
    (loop [board board]
      (if (->> board (every? (fn [[_ c]] (= 1 (count c)))))
        (->> board
             (map (fn [[p c]] [p (first c)]))
             (into {}))
        (let [new-board (->> (for [y (range h)
                                   x (range w)
                                   :let [p [y x]
                                         e (get board p #{"#"})
                                         left (status? (get board [y (dec x)] #{"#"}) open-right?)
                                         right (status? (get board [y (inc x)] #{"#"}) open-left?)
                                         up (status? (get board [(dec y) x] #{"#"}) open-down?)
                                         down (status? (get board [(inc y) x] #{"#"}) open-up?)]]
                               [p (if (= 1 (count e))
                                    e
                                    (let [e (match [left up right down]
                                              [:open :open _ _] #{"J"}
                                              [:open _ :open _] #{"-"}
                                              [:open _ _ :open] #{"7"}
                                              [_ :open :open _] #{"L"}
                                              [_ :open _ :open] #{"|"}
                                              [_ _ :open :open] #{"F"}

                                              [:closed :closed _ _] #{"F"}
                                              [:closed _ :closed _] #{"|"}
                                              [:closed _ _ :closed] #{"L"}
                                              [_ :closed :closed _] #{"7"}
                                              [_ :closed _ :closed] #{"-"}
                                              [_ _ :closed :closed] #{"J"}

                                              [_ _ _ _] e)
                                          e (match [left up right down]
                                              [:open _ _ _] (set/intersection open-left? e)
                                              [_ :open _ _] (set/intersection open-up? e)
                                              [_ _ :open _] (set/intersection open-right? e)
                                              [_ _ _ :open] (set/intersection open-down? e)
                                              [_ _ _ _] e)
                                          e (match [left up right down]
                                              [:closed _ _ _] (set/difference e open-left?)
                                              [_ :closed _ _] (set/difference e open-up?)
                                              [_ _ :closed _] (set/difference e open-right?)
                                              [_ _ _ :closed] (set/difference e open-down?)

                                              [_ _ _ _] e)]
                                      e))])
                             (into {}))]
          (if (= board new-board)
            board
            (recur new-board)))))))

(defn longest-path?
  [board]
  (loop [[[y x :as p] c dir] [[0 0] "F" :right]
         board (->> board
                    (remove (fn [[p c]] (= #{"#"} c)))
                    (into {}))]
    (let [new-p (case dir
                  :left [y (dec x)]
                  :right [y (inc x)]
                  :up [(dec y) x]
                  :down [(inc y) x])
          new-c (board new-p)
          new-dir (case [new-c dir]
                    ["L" :left] :up
                    ["F" :left] :down
                    ["-" :left] :left
                    ["-" :right] :right
                    ["7" :right] :down
                    ["J" :right] :up
                    ["|" :up] :up
                    ["7" :up] :left
                    ["F" :up] :right
                    ["|" :down] :down
                    ["J" :down] :left
                    ["L" :down] :right
                    nil)]
      (cond (and (= [0 0] new-p) (empty? board)) true
            (and new-c new-dir) (recur [new-p new-c new-dir] (dissoc board p))
            :else false))))

(defn complete-loop
  [board h w]
  (let [board (close-loop board h w)
        [p t :as j] (->> board
                         sort
                         (remove (fn [[p t]] (= 1 (count t))))
                         first)]
    (prn [:board (->> board (map (fn [[_ t]] (count t))) (reduce + 0))
          :j j])
    (if (nil? j)
      board
      (->> t
           (map (fn [t] (complete-loop (assoc board p #{t}) h w)))
           (filter longest-path?)
           first))))

(defn part1
  [input]
  (->> (complete input)
       (remove (fn [[_ c]] (contains? #{"#" "."} c)))
       (map (fn [[[y x] c]]
              (let [v ({"|" 2, "-" 3, "F" 5, "7" 7, "L" 11, "J" 13} c)]
                (* v (+ 1 y (* 1000 x))))))
       (reduce + 0)))

(defn part2
  [{:keys [board h w]}]
  (->> (close-loop board h w)
       (map (fn [[p j]] (count j)))
       (reduce * 1)
       #_(map (fn [[[y x] c]]
              (let [v ({"|" 2, "-" 3, "F" 5, "7" 7, "L" 11, "J" 13} c)]
                (* v (+ 1 y (* 1000 x))))))
       #_(reduce + 0)))

(lib/check
  #_#_[part1 sample] 290521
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
  #_#_[part1 puzzle] 7972978718
  #_#_[part2 sample] 662985
  [part2 [".........."
          ".|.F..|..."
          "..|....-.."
          "...L.F-..J"
          "L...#...-."
          ".....-...|"
          "..7#L..|.."
          "|........."
          "..||..-.-."
          ".........."]] 2663193
  #_#_[part2 puzzle] 0)
