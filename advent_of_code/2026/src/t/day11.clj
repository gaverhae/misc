(ns t.day11
  (:require [clojure.core.match :refer [match]]
            [clojure.set :as set]
            [clojure.string :as string]
            [instaparse.core :refer [parser]]
            [t.lib :as lib :refer [->long]]))

(def parse-line
  (parser
    "S := <'acc = '> (plus | minus) (<' '> if)?
     plus = <'acc + '> num
     minus = num <' - acc'>
     num = #'-?\\d+'
     if = <'if acc '> op <' '> num
     <op> = '<' | '>'"))


(defn parse
  [lines]
  (->> lines
       (map parse-line)
       (map (fn [v]
              (match v
                [:S [op [:num n1]]]
                #_=> [op (->long n1)]
                [:S [op [:num n1]] [:if cmp [:num n2]]]
                #_=> [:if [(keyword cmp) (->long n2)]
                      [op (->long n1)]])))))

(defn apply-op
  [acc code]
  (match code
    [op n] (({:plus +, :minus -} op) n acc)
    [:if [cmp n1] [op n2]] (if (({:< <, :> >} cmp) acc n1)
                             (({:plus +, :minus -} op) n2 acc)
                             acc)))

(defn simplify-program
  [code]
  (->> (rest code)
       (reduce (fn [acc el]
                 (let [last-instr (peek acc)
                       combined (match [last-instr el]
                                  [[:plus a] [:plus b]] [[:plus (+ a b)]]
                                  [[:plus a] [:minus b]] [[:minus (- b a)]]
                                  [[:minus a] [:plus b]] [[:minus (+ b a)]]
                                  [[:minus a] [:minus b]] [[:plus (- b a)]]
                                  [_ _] [last-instr el])]
                   (reduce conj (pop acc) combined)))
               [(first code)])))

(defn i+
  [v x]
  (if (or (= v Long/MAX_VALUE) (= v Long/MIN_VALUE))
    v
    (+ v x)))

(defn i-
  [x v]
  (cond (= v Long/MAX_VALUE) Long/MIN_VALUE
        (= v Long/MIN_VALUE) Long/MAX_VALUE
        :else (- x v)))

(defn remove-conditionals
  [code]
  (loop [to-check code
         checked []
         [x y] [Long/MIN_VALUE Long/MAX_VALUE]]
    (assert (<= x y))
    (if (empty? to-check)
      checked
      (let [[op & to-check] to-check]
        (match op
          [:plus z] (recur to-check (conj checked op) [(i+ x z) (i+ y z)])
          [:minus z] (recur to-check (conj checked op) [(i- z y) (i- z x)])
          [:if [:> z] [:plus t]] (cond (> x z) (recur to-check (conj checked [:plus t]) [(i+ x t) (i+ y t)])
                                       (<= y z) (recur to-check checked [x y])
                                       :else (recur to-check (conj checked op) [x (i+ y t)]))
          [:if [:> z] [:minus t]] (cond (> x z) (recur to-check (conj checked [:minus t]) [(i- t y) (i- t x)])
                                        (<= y z) (recur to-check checked [x y])
                                        :else (recur to-check (conj checked op) [(min x (i- t y)) (max z (i- t (inc z)))]))
          [:if [:< z] [:plus t]] (cond (>= x z) (recur to-check checked [x y])
                                       (< y z) (recur to-check (conj checked [:plus t]) [(i+ x t) (i+ y t)])
                                       :else (recur to-check (conj checked op) [(i+ x t) y]))
          [:if [:< z] [:minus t]] (cond (>= x z) (recur to-check checked [x y])
                                        (< y z) (recur to-check (conj checked [:minus t]) [(i- t y) (i- t x)])
                                        :else (recur to-check (conj checked op) [(min z (i- t y)) (max y (i- t x))])))))))

(defn part1
  [ops]
  #_(prn [:ops (count ops) :rem (count (remove-conditionals ops)) :simpl (count (simplify-program ops)) :rem-simpl (count (simplify-program (remove-conditionals ops)))
        :cond-ops (->> ops (keep (fn [op] (= :if (first op)))) count) :rem-ops (->> (remove-conditionals ops) (keep (fn [op] (= :if (first op)))) count)])
  ;; => [:ops 12 :rem 12 :simpl 12 :rem-simpl 12 :cond-ops 12 :rem-ops 12]
  ;;    [:ops 161 :rem 161 :simpl 119 :rem-simpl 119 :cond-ops 161 :rem-ops 161]
  (reduce apply-op 2026 (remove-conditionals (simplify-program ops))))


(defn unapply-op
  [out code]
  (match code
    [:plus n] [(- out n)]
    [:minus n] [(- n out)]
    [:if [:> n1] [:plus n2]] (let [in1 (- out n2)
                                   out1 (if (> in1 n1) (+ in1 n2) in1)
                                   in2 out
                                   out2 (if (> in2 n1) (+ in2 n2) in2)]
                               (cond (= out out1 out2) [in1 in2]
                                     (= out out1) [in1]
                                     (= out out2) [in2]
                                     :else []))
    [:if [:> n1] [:minus n2]] (let [in1 (- n2 out)
                                    out1 (if (> in1 n1) (- n2 in1) in1)
                                    in2 out
                                    out2 (if (> in2 n1) (- n2 in2) in2)]
                                (cond (= out out1 out2) [in1 in2]
                                      (= out out1) [in1]
                                      (= out out2) [in2]
                                      :else []))
    [:if [:< n1] [:plus n2]] (let [in1 (- out n2)
                                   out1 (if (< in1 n1) (+ in1 n2) in1)
                                   in2 out
                                   out2 (if (< in2 n1) (+ in2 n2) in2)]
                               (cond (= out out1 out2) [in1 in2]
                                     (= out out1) [in1]
                                     (= out out2) [in2]
                                     :else []))
    [:if [:< n1] [:minus n2]] (let [in1 (- n2 out)
                                    out1 (if (< in1 n1) (- n2 in1) in1)
                                    in2 out
                                    out2 (if (< in2 n1) (- n2 in2) in2)]
                                (cond (= out out1 out2) [in1 in2]
                                      (= out out1) [in1]
                                      (= out out2) [in2]
                                      :else []))))

(defn compile-op
  [code]
  (eval
    `(fn [~'acc]
       ~(match code
          [op n] `(~({:plus +, :minus -} op) ~n ~'acc)
          [:if [cmp n1] [op n2]] `(if (~({:< <, :> >} cmp) ~'acc ~n1)
                                    (~({:plus +, :minus -} op) ~n2 ~'acc)
                                    ~'acc)))))

(defn compile-unop
  [code]
  (eval
    `(fn [~'out]
       ~(match code
          [:plus n] `[(- ~'out ~n)]
          [:minus n] `[(- ~n ~'out)]
          [:if [:> n1] [:plus n2]] `(let [~'in1 (- ~'out ~n2)
                                          ~'out1 (if (> ~'in1 ~n1) (+ ~'in1 ~n2) ~'in1)
                                          ~'in2 ~'out
                                          ~'out2 (if (> ~'in2 ~n1) (+ ~'in2 ~n2) ~'in2)]
                                      (cond (= ~'out ~'out1 ~'out2) [~'in1 ~'in2]
                                            (= ~'out ~'out1) [~'in1]
                                            (= ~'out ~'out2) [~'in2]
                                            :else []))
          [:if [:> n1] [:minus n2]] `(let [~'in1 (- ~n2 ~'out)
                                           ~'out1 (if (> ~'in1 ~n1) (- ~n2 ~'in1) ~'in1)
                                           ~'in2 ~'out
                                           ~'out2 (if (> ~'in2 ~n1) (- ~n2 ~'in2) ~'in2)]
                                       (cond (= ~'out ~'out1 ~'out2) [~'in1 ~'in2]
                                             (= ~'out ~'out1) [~'in1]
                                             (= ~'out ~'out2) [~'in2]
                                             :else []))
          [:if [:< n1] [:plus n2]] `(let [~'in1 (- ~'out ~n2)
                                          ~'out1 (if (< ~'in1 ~n1) (+ ~'in1 ~n2) ~'in1)
                                          ~'in2 ~'out
                                          ~'out2 (if (< ~'in2 ~n1) (+ ~'in2 ~n2) ~'in2)]
                                      (cond (= ~'out ~'out1 ~'out2) [~'in1 ~'in2]
                                            (= ~'out ~'out1) [~'in1]
                                            (= ~'out ~'out2) [~'in2]
                                            :else []))
          [:if [:< n1] [:minus n2]] `(let [~'in1 (- ~n2 ~'out)
                                           ~'out1 (if (< ~'in1 ~n1) (- ~n2 ~'in1) ~'in1)
                                           ~'in2 ~'out
                                           ~'out2 (if (< ~'in2 ~n1) (- ~n2 ~'in2) ~'in2)]
                                       (cond (= ~'out ~'out1 ~'out2) [~'in1 ~'in2]
                                             (= ~'out ~'out1) [~'in1]
                                             (= ~'out ~'out2) [~'in2]
                                             :else []))))))

(defn time-since
  [then]
  (let [d (java.time.Duration/between then (java.time.Instant/now))]
    (format "%02d:%02d:%02d"
            (+ (* 24 (java.time.Duration/.toDaysPart d)) (java.time.Duration/.toHoursPart d))
            (java.time.Duration/.toMinutesPart d)
            (java.time.Duration/.toSecondsPart d))))

;; TODO: loop?
(def insert
  (fn ! [s c]
    (if (empty? s)
      [[c c]]
      (let [[a b] (first s)]
        (cond (<= a c b) s
              (= (inc b) c) (let [s (rest s)]
                              (if (empty? s)
                                [[a c]]
                                (let [[[d e] & s] s]
                                  (if (= d (inc c))
                                    (cons [a e] s)
                                    (cons [a c] (cons [d e] s))))))
              (= (dec a) c) (cons [c b] (rest s))
              (< c a) (cons [c c] s)
              (> c b) (cons [a b] (! (rest s) c)))))))

(comment

(insert [[0 1] [4 5] [7 7] [9 9]] 8)
([0 1] [4 5] [7 9])
([0 1] [4 5] [7 8] [9 9])

(reduce insert () (shuffle (range 100000)))

(-> ()
    (insert 5)
    (insert 3)
    (insert 12)
    (insert 6)
    )
([3 3] [5 6] [12 12])

(+ 38338689395801
   82548811147583)

(- -82548811147583 161390634234188)
-243939445381771

(def p (shuffle (range 100)))
(reduce insert () p)
(-> p)
[70 34 88 53 11 95 94 83 27 52 33 86 1 17 0 66 6 78 39 2 16 77 91 76 15 31 40 30 93 21 8 56 84 82 5 43 59 62 45 38 26 29 3 9 73 32 12 54 46 48 87 79 85 98 23 68 80 42 67 7 57 25 74 14 10 81 61 49 90 44 37 69 55 35 19 89 13 58 36 4 64 92 71 22 63 96 99 47 20 24 75 72 65 60 41 18 28 97 51 50]
([0 4] [5 7] [8 10] [11 13] [14 18] [19 20] [21 22] [23 24] [25 28] [29 32] [33 36] [37 41] [42 44] [45 47] [48 50] [51 55] [56 58] [59 60] [61 63] [64 65] [66 67] [68 69] [70 72] [73 75] [76 81] [82 85] [86 87] [88 89] [90 92] [93 97] [98 99])

(def p (shuffle (range 10)))
(reduce insert () p)
([0 3] [4 6] [7 8] [9 9])
(-> p)
[4 7 1 9 5 0 8 2 3 6]
(reductions insert () p)
(()
 [[4 4]]
 ([4 4] [7 7])
 ([1 1] [4 4] [7 7])
 ([1 1] [4 4] [7 7] [9 9])
 ([1 1] [4 5] [7 7] [9 9])
 ([0 1] [4 5] [7 7] [9 9])
 ([0 1] [4 5] [7 8] [9 9])
 ([0 2] [4 5] [7 8] [9 9])
 ([0 3] [4 5] [7 8] [9 9])
 ([0 3] [4 6] [7 8] [9 9]))

)

(defn reverse-intervals
  [op [x y]]
  (match op
    [:plus z] [[(- x z) (- y z)]]
    [:minus z] [[(- z y) (- z x)]]
    [:if [_ z] [:plus t]] [[(apply min (concat (unapply-op x op) (unapply-op z op)))
                            (apply max (concat (unapply-op y op) (unapply-op z op)))]]
    [:if [_ z] [:minus t]] [[(apply min (concat (unapply-op y op) (unapply-op z op)))
                             (apply max (concat (unapply-op x op) (unapply-op z op)))]]))

#_(defn part2
  [input & [n]]
  #_(prn [:in (count input) input])
  #_(prn [:sim (count (simplify-program input)) (simplify-program input)])
  (let [start (java.time.Instant/now)
        code (->> input simplify-program (map compile-unop) reverse)
        code (cond->> code n (take n))
        candidates (reduce (fn [{:keys [candidates code-so-far]} line]
                             (let [code-so-far (cons line code-so-far)
                                   #_#_insert (fn ! [s c]
                                            (if (empty? s)
                                              [[c c]]
                                              (let [[a b] (first s)]
                                                (cond (<= a c b) s
                                                      (= (inc b) c) (let [s (rest s)]
                                                                      (if (empty? s)
                                                                        [[a c]]
                                                                        (let [[[d e] & s] s]
                                                                          (if (= d c)
                                                                            (cons [a e] s)
                                                                            (cons [a c] (cons [d e] s))))))
                                                      (= (dec a) c) (cons [c b] (rest s))
                                                      (< c a) (cons [c c] s)
                                                      (> c b) (cons [a b] (! (rest s) c))))))
                                   cheat (->> (first candidates) (map line) (apply concat) sort ((juxt first last)) vector)
                                   candidates (->> candidates
                                                   (mapcat (fn [[a b]] (->> (range a (inc b)) (mapcat line))))
                                                   (reduce insert ())
                                                   #_(reduce (fn [[m M] e]
                                                             [(min m e) (max M e)])
                                                           [Long/MAX_VALUE Long/MIN_VALUE])
                                                   #_vector
                                                   )
                                   #_#_candidates (->> candidates
                                                   (mapcat (fn [[a b]]
                                                             (->> [a b]
                                                                  (mapcat line))))
                                                   sort
                                                   ((juxt first last))
                                                   vector)]
                               (prn candidates)
                               #_(prn [(time-since start) :code (count code-so-far) :candidates (count candidates) candidates])
                               #_(prn [(time-since start) :code (count code-so-far) :cheat----- (count cheat) cheat])
                               {:code-so-far code-so-far
                                :candidates candidates}))
                           {:candidates [[2026 2026]]
                            :code-so-far []}
                           code)]
    #_(prn [:final candidates])
    (->> (:candidates candidates)
         (map (fn [[a b]] (inc (- b a))))
         (reduce + 0))))

(defn merge-intervals
  [inters]
  (let [inters (sort inters)]
    (reduce (fn [acc [c d]]
              (let [[a b] (peek acc)
                    acc (pop acc)]
                ;; sorted, so (<= a c) always
                (cond (<= a c (inc b)) (conj acc [a (max b d)])
                      (< (inc b) c) (conj acc [a b] [c d]))))
            [(first inters)]
            (rest inters))))

(merge-intervals [[1 4] [3 6] [1 12] [22 32]])
[[1 12] [22 32]]

(defn range-intersect
  [[a b] [c d]]
  (when (not (or (< b c) (< d a)))
    [(max a c) (min b d)]))

(defn unapply-op-int
  [op]
  (match op
    [:plus t] (fn [[x y]] [[(- x t) (- y t)]])
    [:minus t] (fn [[x y]] [[(- t y) (- t x)]])
    [:if [_ z] _]
    (let [f (compile-op op)
          -inf Long/MIN_VALUE
          +inf Long/MAX_VALUE
          semi-line (fn [dir]
                      (let [s (f (+ z dir))
                            d (f (+ z dir dir))
                            e (if (pos? (- d s)) +inf -inf)]
                        (vec (sort [s e]))))
          before-z (semi-line -1)
          after-z (semi-line +1)]
      (fn [[x y]]
        (prn [:x-y [x y]])
        (prn [:op op])
        (let [[a b] (range-intersect [x y] before-z)]
          (prn [:before before-z :before-int [a b]
                :int-before (when (and a b)
                              [(- z 1 (- b a) (- (f (- z 1)) b))
                               (- z 1         (- (f (- z 1)) b))])]))
        (let [[a b] (range-intersect [x y] after-z)]
          (prn [:after after-z :after-int [a b]
                :int-after (when (and a b)
                             [(+ z 1 (- a (f (+ z 1))))
                              (+ z 1 (- a (f (+ z 1))) (- b a))])]))
        (prn [:r (concat (when (<= x z y) [[z z]])
                         (when-let [[a b] (range-intersect [x y] before-z)]
                           [[(- z 1 (- b a) (- (f (- z 1)) b))
                             (- z 1         (- (f (- z 1)) b))]])
                         (when-let [[a b] (range-intersect [x y] after-z)]
                           [[(+ z 1 (- a (f (+ z 1))))
                             (+ z 1 (- a (f (+ z 1))) (- b a))]]))])
        (concat (when (<= x z y) [[z z]])
                (when-let [[a b] (range-intersect [x y] before-z)]
                  (let [l (- b a)
                        s (cond (= a (f (- z 1))) (- z 1)
                                (> a (f (- z 1))) (- z 1 (- a (f (- z 1))))
                                (< b (f (- z 1))) (- z 1 (- (f (- z 1)) b)))]
                    [[(- s l) s]]))
                (when-let [[a b] (range-intersect [x y] after-z)]
                  (let [l (- b a)
                        s (cond (= a (f (+ z 1))) (+ z 1)
                                (> a (f (+ z 1))) (+ z 1 (- a (f (+ z 1))))
                                (< b (f (+ z 1))) (+ z 1 (- (f (+ z 1)) b)))]
                    [[s (+ s l)]])))))))

(defn part2
  [input & [n]]
  (let [code (reverse (simplify-program input))]
    (loop [intervals [[2026 2026]]
           code (cond->> code n (take n))]
      (prn [:ints intervals])
      (if (empty? code)
        (->> intervals (map (fn [[a b]] (- b a -1))) (reduce + 0))
        (let [[op & code] code]
          (recur (->> intervals
                      (mapcat (unapply-op-int op))
                      #_((fn [x] (prn [:ints-before-merge x]) x))
                      merge-intervals)
                 code))))))

(lib/check
  #_#_[part1 sample] 3545
  #_#_[part1 puzzle] 1997740
  [part2 sample] 40
  #_#_[part2 puzzle 10] 32
  #_#_[part2 puzzle 20] 2048
  #_#_[part2 puzzle 30] 65536
  #_#_[part2 puzzle 40] 996265
  #_#_[part2 puzzle 50] 12874041
  #_#_[part2 puzzle 60] 180179512
  #_#_[part2 puzzle] 0)
