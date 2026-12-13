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

(defn encode
  [board]
  (->> board
       (map (fn [[p c]] [p (if (= "." c)
                             #{"-" "L" "J" "F" "7" "|"}
                             #{c})]))
       (into {})))

(defn close-loop
  [board]
  (let [h (->> board (map key) (map first) (apply max) inc)
        w (->> board (map key) (map second) (apply max) inc)
        open-left? #{"7" "J" "-"}
        open-down? #{"7" "F" "|"}
        open-up? #{"J" "L" "|"}
        open-right? #{"F" "L" "-"}
        status? (fn [v open-dir?] (cond (set/subset? v open-dir?) :open
                                        (empty? (set/intersection v open-dir?)) :closed
                                        :else :unknown))]
    (loop [board board]
      #_(prn [:board (sort board)])
      (if (->> board (every? (fn [[_ c]] (= 1 (count c)))))
        board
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

(defn make-numeric
  [board]
  (->> board
       (map (fn [[[y x] j]]
              [[y x] (->> j
                          (keep (fn [c] (case c
                                          "J" [[(dec y) x] [y (dec x)]]
                                          "L" [[(dec y) x] [y (inc x)]]
                                          "F" [[(inc y) x] [y (inc x)]]
                                          "-" [[y (inc x)] [y (dec x)]]
                                          "|" [[(inc y) x] [(dec y) x]]
                                          "7" [[(inc y) x] [y (dec x)]]
                                          nil)))
                          set)]))
       (remove (fn [[p j]] (empty? j)))
       (into {})))

(defn reduce-network
  [board]
  (loop [to-process (keys board)
         processed board]
    (if (empty? to-process)
      (->> processed
           (remove (fn [[_ x]] (empty? x)))
           (into {}))
      (let [[[y1 x1] & to-process] to-process
            j (board [y1 x1])]
        (if (= 1 (count j))
          (let [[[y2 x2] [y3 x3]] (first j)]
            (recur to-process
                   (-> processed
                       (dissoc [y1 x1])
                       (update [y2 x2] (fn [j]
                                         (->> j
                                              (map (fn [cnx]
                                                     (->> cnx
                                                          (mapv (fn [p]
                                                                  (if (= p [y1 x1])
                                                                    [y3 x3]
                                                                    p))))))
                                              set)))
                       (update [y3 x3] (fn [j]
                                         (->> j
                                              (map (fn [cnx]
                                                     (->> cnx
                                                          (mapv (fn [p]
                                                                  (if (= p [y1 x1])
                                                                    [y2 x2]
                                                                    p))))))
                                              set))))))
          (recur to-process processed))))))

#_(loop [to-check [[[[[0 0] "F" :right]] (->> (dissoc board [0 0])
                                            (remove (fn [[p c]] (= #{"#"} c)))
                                            (into {}))]]
       i 1]
  (if (empty? to-check)
    :error
    (let [[[path board] & to-check] to-check]
      (when (zero? (rem i 10000000))
        (prn [(subs (str (java.time.Instant/now)) 11 19) :path (count path) :board (count board) :to-check (format "% 8.2f"
                                                                                                                   (/ (->> to-check (map second) (map count) (reduce + 0))
                                                                                                                      (count to-check)
                                                                                                                      1.0))]))
      (let [[[y x] c dir] (peek path)
            new-pos (case dir
                      :left [y (dec x)]
                      :right [y (inc x)]
                      :up [(dec y) x]
                      :down [(inc y) x])]
        (if (and (= [0 0] new-pos) (empty? board))
          path
          (recur (->> (get board new-pos)
                      (filter (case dir
                                :left #{"L" "F" "-"}
                                :right #{"7" "-" "J"}
                                :up #{"|" "7" "F"}
                                :down #{"|" "J" "L"}))
                      (map (fn [c]
                             [new-pos c (case [c dir]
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
                                          ["L" :down] :right)]))
                      (map (fn [p]
                             [(conj path p) (dissoc board new-pos)]))
                      (reduce (fn [acc el] (cons el acc)) to-check))
                 (inc i)))))))

(defn part1
  [input]
  (->> (complete input)
       (remove (fn [[_ c]] (contains? #{"#" "."} c)))
       (map (fn [[[y x] c]]
              (let [v ({"|" 2, "-" 3, "F" 5, "7" 7, "L" 11, "J" 13} c)]
                (* v (+ 1 y (* 1000 x))))))
       (reduce + 0)))

(defn single-loop?
  [graph]
  (let [g (->> (make-numeric graph)
               (remove (fn [[p s]] (= s #{"#"})))
               (into {}))]
    (loop [l #{[0 0]}]
      (if (= (count l) (count g))
        true
        (let [new-l (->> l (mapcat g) (apply concat) (concat l) set)]
          #_(prn [:loop? (count new-l) (count g) (= new-l l)])
          (if (= new-l l)
            false
            (recur new-l)))))))

(defn choiceless-loop
  [graph start]
  (let [graph (->> (make-numeric graph)
                   (remove (fn [[p s]] (= s #{"#"})))
                   (into {}))]
    (loop [l #{}
           to-expand [start]]
      #_(prn [:l l :to-expand to-expand])
      (if (empty? to-expand)
        (count l)
        (let [[e & to-expand] to-expand
              opts (get graph e)]
          (if (> (count opts) 1)
            :choice
            (recur (conj l e)
                   (->> (concat to-expand (first opts))
                        (remove l)))))))))

(defn complete-single-loop
  [graph]
  (let [choice (->> graph
                    (some (fn [[p cs]] (when (> (count cs) 1) [p cs]))))]
    #_(prn [:graph (sort graph)])
    (prn [:choice choice])
    (cond (and (nil? choice) (single-loop? graph)) graph
          (nil? choice) nil
          :else
          (let [[p opts] choice]
            (->> opts
                 (some (fn [opt]
                         (let [g (-> graph (assoc p #{opt}) close-loop)
                               l? (choiceless-loop g p)]
                           (cond (= :choice l?)
                                 #_=> (complete-single-loop g)
                                 (and (int? l?) (= l? (->> g (remove (fn [[p s]] (= s #{"#"}))) count)))
                                 #_=> g
                                 (int? l?)
                                 #_=> nil)))))))))

(defn time-since
  [then]
  (let [d (java.time.Duration/between then (java.time.Instant/now))]
    (format "%02d:%02d:%02d"
            (+ (* 24 (java.time.Duration/.toDaysPart d)) (java.time.Duration/.toHoursPart d))
            (java.time.Duration/.toMinutesPart d)
            (java.time.Duration/.toSecondsPart d))))

(defn complete-single-loop-2
  [graph]
  (let [start-time (java.time.Instant/now)
        graph-size (->> graph (remove (fn [[p s]] (= s #{"#"}))) count)]
    (loop [graph graph
           choices (->> graph
                        (keep (fn [[p cs]] (when (> (count cs) 1) [p cs])))
                        (mapcat (fn [[p cs]] (->> cs (map (fn [c] [p c]))))))]
      (cond (and (empty? choices) (single-loop? graph)) graph
            (empty? choices) :error
            :else
            (let [[[p opt] & choices] choices
                  new-graph (-> graph (assoc p #{opt}) close-loop)
                  l? (choiceless-loop new-graph p)]
              (cond (= l? graph-size)
                    #_=> (recur new-graph [])
                    (and (int? l?) (< l? graph-size))
                    #_=> (let [graph (-> graph
                                         (update p disj opt)
                                         close-loop)
                               choices (->> graph
                                            (keep (fn [[p cs]] (when (> (count cs) 1) [p cs])))
                                            (mapcat (fn [[p cs]] (->> cs (map (fn [c] [p c]))))))]
                           (prn [(time-since start-time)
                                 :choices-reset (count choices)])
                           (recur graph choices))
                    :else (recur graph choices)))))))

(defn part2
  [{:keys [board h w]}]
  (->> (close-loop (encode board))
       (complete-single-loop-2)
       (remove (fn [[[y x] c]] (= c #{"#"})))
       (map (fn [[[y x] c]]
              (let [c (first c)
                    v ({"|" 2, "-" 3, "F" 5, "7" 7, "L" 11, "J" 13} c)]
                (* v (+ 1 y (* 1000 x))))))
       (reduce + 0)))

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
  #_#_[part2 [".........."
          ".|.F..|..."
          "..|....-.."
          "...L.F-..J"
          "L...#...-."
          ".....-...|"
          "..7#L..|.."
          "|........."
          "..||..-.-."
          ".........."]] 2663193
  [part2 puzzle] 8699919838)
