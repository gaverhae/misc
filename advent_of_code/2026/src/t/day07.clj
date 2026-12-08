(ns t.day07
  (:require [clojure.core.match :refer [match]]
            [clojure.set :as set]
            [clojure.string :as string]
            [clojure.walk :refer [postwalk]]
            [instaparse.core :refer [parser]]
            [t.lib :as lib :refer [->long]]))

(def p
  (parser
    "S := is-at | is-from | between
     is-at := name <' is at '> num <','> num
     is-from := name <' is '> num <','> num <' from '> name
     between := name <' is between '> name <' and '> name
     name := #'[^ ]+'
     num := #'[-+]?\\d+'"))

(defn parse
  [lines]
  (->> lines
       (map (fn [line]
              (match (second (p line))
                [:is-at [:name a] [:num y] [:num x]] {a [:lit [(->long y) (->long x)]]}
                [:is-from [:name a] [:num dy] [:num dx] [:name b]] {a [:+ [:lit [(->long dy) (->long dx)]] [:ref b]]
                                                                    b [:+ [:lit [(- (->long dy)) (- (->long dx))]] [:ref a]]}
                [:between [:name a] [:name b] [:name c]] {a [:+ [:div [:ref b]] [:div [:ref c]]]
                                                          b [:- [:mult [:ref a]] [:ref c]]
                                                          c [:- [:mult [:ref a]] [:ref b]]})))
       set))

(defn select-relevant-rules
  [rules label]
  (let [label->rules (->> rules
                          (mapcat (fn [r]
                                    (match r
                                      [:= [:ref a] _] [[a r]]
                                      [:= [:ref a] [:+ [:ref b] _]] [[a r] [b r]]
                                      [:= [:ref a] [:div [:+ [:ref b] [:ref c]]]] [[a r] [b r] [c r]])))
                          (reduce (fn [acc [l r]]
                                    (update acc l (fnil conj #{}) r))
                                  {}))
        rule->labels (->> label->rules
                          (mapcat (fn [[l rs]]
                                    (->> rs (map (fn [r] [r l])))))
                          (reduce (fn [acc [r l]]
                                    (update acc r (fnil conj #{}) l))))
        h (fn ! [labels rules])]))

(defn simplify-step
  [expression]
  (->> expression
       (postwalk
         (fn [form]
           (match [form]
             [[:- [:- a]]] a
             [[:- a b]] [:+ a [:- b]]
             [[:- [:lit [y x]]]] [:lit [(- y) (- x)]]
             [[:+ [:lit [0 0]] a]] a
             [[:+ [:lit [y1 x1]] [:lit [y2 x2]]]] [:lit [(+ y1 y2) (+ x1 x2)]]

             [[:+ a [:lit b]]] [:+ [:lit b] a]
             [[:+ [:lit a] [:+ [:lit b] c]]] [:+ [:+ [:lit a] [:lit b]] c]
             [[:+ [:+ [:lit a] b] [:lit c]]] [:+ [:+ [:lit a] [:lit c]] b]
             [[:+ [:+ [:lit a] b] [:+ [:lit c] d]]] [:+ [:+ [:lit a] [:lit c]] [:+ b d]]
             [[:- [:+ a b]]] [:+ [:- a] [:- b]]

             [[:div [:+ a b]]] [:+ [:div a] [:div b]]
             [[:mult [:+ a b]]] [:+ [:mult a] [:mult b]]
             [[:div [:mult a]]] a
             [[:mult [:div a]]] a
             [[:div [:lit [y x]]]] [:lit [(/ y 2) (/ x 2)]]
             [[:mult [:lit [y x]]]] [:lit [(* y 2) (* x 2)]]

             [[:mult [:- a]]] [:- [:mult a]]
             [[:div [:- a]]] [:- [:div a]]

             [_] form)))))

(defn simplify-expr
  [expr]
  (loop [expr expr]
    (let [new-expr (simplify-step expr)]
      (if (= new-expr expr)
        expr
        (recur new-expr)))))

(defn replace-in
  [expression reference replacement]
  (->> expression
       (postwalk
         (fn [form]
           (if (= form [:ref reference])
             replacement
             form)))))

(def mt-q clojure.lang.PersistentQueue/EMPTY)

#_(defn solve
  [exprs label]
  (loop [exprs (into mt-q exprs)
         last-expr nil]
    (let [[expr exprs] ((juxt peek pop) exprs)]
      (match expr
        [:= [:ref label] [:lit a]] a
        [:= [:ref label] a] (if (= expr last-expr)
                              (do
                                (prn [:count (count exprs)])
                                (prn [:exprs (seq exprs)])
                                (prn [:expr expr])
                                  :error)
                              (recur (conj exprs (simplify-expr expr))
                                     expr))
        [:= [:ref r] a] (recur (->> exprs (map (replace-expr r a)) (into mt-q))
                               last-expr)
        _ (let [se (simplify-expr expr)]
            (when (= se expr)
              (throw (ex-info "not simplified" {:expr expr
                                                :exprs (count exprs)})))
            (recur (conj exprs se)
                   last-expr))))))

(defn find-label
  [expr]
  (match expr
    [:ref a] a
    [& _] (some find-label expr)
    _ nil))

(defn reduce-rule
  [rules label]
  (loop [to-expand (->> (get rules label)
                        (map (fn [expr] [expr (dissoc rules label)])))]
    (prn [:ex (count to-expand) (->> to-expand
                                     (map (fn [[_ rules]] (count rules)))
                                     frequencies
                                     sort)])
    (if (empty? to-expand)
      :error
      (let [[[expr rules] & to-expand] to-expand]
        (if-let [l (find-label expr)]
          (recur (->> (get rules l)
                      (map (fn [r]
                             (let [rules (->> (dissoc rules l)
                                              (map (fn [[lab rs]]
                                                     [lab (->> rs
                                                               (map (fn [e]
                                                                      (simplify-expr
                                                                        (replace-in e l r))))
                                                               set)]))
                                              (into {}))]
                               [(simplify-expr (replace-in expr l r))
                                rules])))
                      (reduce (fn [acc l] (cons l acc)) to-expand)))
          expr)))))

(defn find-ruleset
  [label->rules top-label]
  (let [rule->labels (fn [rule]
                       (match rule
                         [:lit _] #{}
                         [:+ [:lit _] [:ref b]] #{b}
                         [:+ [:lit _] [:ref a]] #{a}
                         [:+ [:div [:ref b]] [:div [:ref c]]] #{c b}
                         [:- [:mult [:ref a]] [:ref c]] #{a c}
                         [:- [:mult [:ref a]] [:ref b]] #{a b}))
        rules (->> label->rules
                   (map (fn [[l rs]] [l (->> rs (map rule->labels) (into #{}))]))
                   (into {}))]
  (loop [to-expand (->> (get rules top-label)
                        (map (fn [expr]
                               [expr
                                (->> (dissoc rules top-label)
                                     (map (fn [[lab rs]]
                                            [lab
                                             (->> rs
                                                  (map (fn [e] (disj e top-label)))
                                                  set)]))
                                     (into {}))])))]
    (prn [:ex (count to-expand) (->> to-expand
                                     (map (fn [[_ rules]] (count rules)))
                                     frequencies
                                     sort)])
    (if (empty? to-expand)
      :error
      (let [[[expr rules] & to-expand] to-expand]
        (prn [:expr expr])
        (if-let [l (first expr)]
          (recur (reduce (fn [acc l] (cons l acc))
                         to-expand
                         (->> (get rules l)
                              (map (fn [rule]
                                     (prn [:rule rule])
                                     [(-> expr
                                          (disj l)
                                          (set/union rule))
                                      (->> (dissoc rules l)
                                           (map (fn [[lab rs]]
                                                  [lab (->> rs
                                                            (map (fn [e] (disj e l)))
                                                            set)]))
                                           (into {}))])))))
          expr))))))

(defn reduce-rule
  [rules label]
  (loop [to-expand [[[:ref label] rules]]]
    #_(prn [:ex (count to-expand) (->> to-expand
                                     (map (fn [[_ rules]] (count rules)))
                                     frequencies
                                     sort)])
    (if (empty? to-expand)
      :error
      (let [[[expr rules] & to-expand] to-expand]
        #_(prn expr)
        (when-let [l (find-label expr)]
          (when (empty? (->> rules (filter (fn [rule] (contains? rule l)))))
            (println)
            (println)
            (prn expr)
            (println)
            (println)))
        (if-let [l (find-label expr)]
          (let [applicable-rules (->> rules
                                      (filter (fn [rule]
                                                (contains? rule l))))]
            (if (empty? applicable-rules)
              (recur (cons [(replace-in expr l [:param l]) rules]
                           to-expand))
              (recur (->> applicable-rules
                          (map (fn [rule]
                                 #_(prn [:rule expr l :=> (rule l)])
                                 (let [applicable-rule (get rule l)]
                                   [(simplify-expr (replace-in expr l applicable-rule))
                                    (->> (disj rules rule)
                                         (map (fn [rule]
                                                (->> (dissoc rule l)
                                                     (map (fn [[v r]]
                                                            [v (simplify-expr
                                                                 (replace-in r l applicable-rule))]))
                                                     (into {}))))
                                         set)])))
                          (concat to-expand)
                          doall))))
          expr)))))

(def p1 (->> @puzzle))

(take 2 p1)
({"MMHMT" [:lit [10835 15843]]} {"FHDD" [:+ [:lit [193 49]] [:ref "HDRQM"]], "HDRQM" [:+ [:lit [-193 -49]] [:ref "FHDD"]]})

(count p1)
784

(def p2
  (loop [p p1]
    (if-let [[label lit] (->> p
                              (some (fn [rule]
                                      (->> rule
                                           (filter (fn [[l r]]
                                                     (= (first r) :lit)))
                                           first))))]
      (recur (->> p
                  (map (fn [rule]
                         (->> (dissoc rule label)
                              (map (fn [[l r]]
                                     [l (simplify-expr (replace-in r l lit))]))
                              (into {}))))
                  set))
      p)))

(count p2)
679

(take 5 p2)
({"PDVRK" [:+ [:mult [:ref "FT"]] [:- [:ref "QMWD"]]], "QMWD" [:+ [:mult [:ref "FT"]] [:- [:ref "PDVRK"]]]} {"FHDD" [:+ [:lit [193 49]] [:ref "HDRQM"]], "HDRQM" [:+ [:lit [-193 -49]] [:ref "FHDD"]]} {"MGPV" [:+ [:div [:ref "KSFJB"]] [:div [:ref "RT"]]], "KSFJB" [:+ [:mult [:ref "MGPV"]] [:- [:ref "RT"]]], "RT" [:+ [:mult [:ref "MGPV"]] [:- [:ref "KSFJB"]]]} {"FBVBKM" [:+ [:lit [-22 -336]] [:ref "QDCG"]], "QDCG" [:+ [:lit [22 336]] [:ref "FBVBKM"]]} {"MPVJSR" [:+ [:div [:ref "RG"]] [:div [:ref "JWHG"]]], "RG" [:+ [:mult [:ref "MPVJSR"]] [:- [:ref "JWHG"]]], "JWHG" [:+ [:mult [:ref "MPVJSR"]] [:- [:ref "RG"]]]})


(defn part1
  [input]
  (reduce-rule input "SHOVEL"))

(defn part2
  [input]
  (reduce-rule input "X"))

(lib/check
  #_#_[part1 sample] [:lit [10185 13797]]
  #_#_[part1 puzzle] [:lit [15794 14080]]
  [part2 puzzle] 0)
