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
                                  (if (= d c)
                                    (cons [a e] s)
                                    (cons [a c] (cons [d e] s))))))
              (= (dec a) c) (cons [c b] (rest s))
              (< c a) (cons [c c] s)
              (> c b) (cons [a b] (! (rest s) c)))))))

(comment

(-> ()
    (insert 5)
    (insert 3)
    (insert 12)
    (insert 6)
    )
([3 3] [5 6] [12 12])
)

(+ 38338689395801
   82548811147583)

(- -82548811147583 161390634234188)
-243939445381771

(defn part2
  [input]
  #_(prn [:in (count input) input])
  #_(prn [:sim (count (simplify-program input)) (simplify-program input)])
  (let [start (java.time.Instant/now)
        code (->> input simplify-program (map compile-unop) reverse)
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
                                                   #_(reduce insert ())
                                                   (reduce (fn [[m M] e]
                                                             [(min m e) (max M e)])
                                                           [Long/MAX_VALUE Long/MIN_VALUE])
                                                   vector
                                                   )
                                   #_#_candidates (->> candidates
                                                   (mapcat (fn [[a b]]
                                                             (->> [a b]
                                                                  (mapcat line))))
                                                   sort
                                                   ((juxt first last))
                                                   vector)]
                               (println)
                               (prn [(time-since start) :code (count code-so-far) :candidates (count candidates) candidates])
                               (prn [(time-since start) :code (count code-so-far) :candidates (count cheat) cheat])
                               (println)
                               {:code-so-far code-so-far
                                :candidates candidates}))
                           {:candidates [[2026 2026]]
                            :code-so-far []}
                           code)]
    (prn [:final candidates])
    (->> (:candidates candidates)
         (map (fn [[a b]] (inc (- b a))))
         (reduce + 0))))

(lib/check
  #_#_[part1 sample] 3545
  #_#_[part1 puzzle] 1997740
  #_#_[part2 sample] 40
  [part2 puzzle] 0)
