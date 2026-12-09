(ns ^:test-refresh/focus t.day09
  (:require [clojure.core.match :refer [match]]
            [clojure.set :as set]
            [clojure.string :as string]
            [instaparse.core :refer [parser]]
            [t.lib :as lib :refer [->long]]))

(defn parse
  [lines]
  lines)

(defn part1
  [input]
  input)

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
