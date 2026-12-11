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

(defn part1
  [ops]
  (reduce apply-op 2026 ops))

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
                                     :else (throw (ex-info "unexpected" {:out [out out1 out2], :code code, :in [in1 in2]}))))
    [:if [:> n1] [:minus n2]] (let [in1 (- n2 out)
                                    out1 (if (> in1 n1) (- n2 in1) in1)
                                    in2 out
                                    out2 (if (> in2 n1) (- n2 in2) in2)]
                                (cond (= out out1 out2) [in1 in2]
                                      (= out out1) [in1]
                                      (= out out2) [in2]
                                      :else (throw (ex-info "unexpected" {:out [out out1 out2], :code code, :in [in1 in2]}))))
    [:if [:< n1] [:plus n2]] (let [in1 (- out n2)
                                   out1 (if (< in1 n1) (+ in1 n2) in1)
                                   in2 out
                                   out2 (if (< in2 n1) (+ in2 n2) in2)]
                               (cond (= out out1 out2) [in1 in2]
                                     (= out out1) [in1]
                                     (= out out2) [in2]
                                     :else (throw (ex-info "unexpected" {:out [out out1 out2], :code code, :in [in1 in2]}))))
    [:if [:< n1] [:minus n2]] (let [in1 (- n2 out)
                                    out1 (if (< in1 n1) (- n2 in1) in1)
                                    in2 out
                                    out2 (if (> in2 n1) (- n2 in2) in2)]
                                (cond (= out out1 out2) [in1 in2]
                                      (= out out1) [in1]
                                      (= out out2) [in2]
                                      :else (throw (ex-info "unexpected" {:out [out out1 out2], :code code, :in [in1 in2]}))))))

(defn compile-op
  [code]
  (eval
    `(fn [~'acc]
       ~(match code
          [op n] `(~({:plus +, :minus -} op) ~n ~'acc)
          [:if [cmp n1] [op n2]] `(if (~({:< <, :> >} cmp) ~'acc ~n1)
                                    (~({:plus +, :minus -} op) ~n2 ~'acc)
                                    ~'acc)))))

#_(defn compile-unop
  [code]
  (eval
    `(fn [~'acc]
       ~(match code
          [:plus n] ~[(- acc n)]
          [:minus n] [(- n acc)]
          [:if _ [:plus n]] [(- acc n) acc]
          [:if _ [:minus n]] [(- n acc) acc]))))

(defn part2
  [input]
  (let [candidates (reduce (fn [{:keys [candidates code-so-far]} line]
                             (prn [:code (count code-so-far) :candidates (count candidates)])
                             (let [code-so-far (cons line code-so-far)
                                   candidates (->> candidates
                                                   (mapcat (fn [out] (unapply-op out line)))
                                                   (filter (fn [in] (= 2026 (reduce apply-op in code-so-far))))
                                                   set)]
                               {:code-so-far code-so-far
                                :candidates candidates}))
                           {:candidates [2026]
                            :code-so-far []}
                           (reverse input))]
    (->> candidates
         #_(filter (fn [s] (= 2026 (reduce apply-op s input))))
         #_count)))

(lib/check
  [part1 sample] 3545
  [part1 puzzle] 1997740
  [part2 sample] 40
  #_#_[part2 puzzle] 0)
