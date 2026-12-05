(ns ^:test-refresh/focus t.day05
  (:require [clojure.core.match :refer [match]]
            [clojure.set :as set]
            [clojure.string :as string]
            [instaparse.core :refer [parser]]
            [t.lib :as lib :refer [->long]]))

(defn parse
  [lines]
  (->> lines
       (map (fn [l]
              (let [buttons (string/split l #" ")]
                (->> buttons
                     (map (fn [b]
                            (re-matches #"\[(\d)\]" b)
                            (if-let [[_ n] (re-matches #"\[(\d)\]" b)]
                              [:input (->long (str n))]
                              (if-let [[_ n] (re-matches #"\[\*(\d)\]" b)]
                                [:mult (->long (str n))]
                                (if-let [[_ n] (re-matches #"\[/(\d)\]" b)]
                                  [:div (->long (str n))]
                                  (if-let [[_ a b] (re-matches #"\[(\d)->(\d)\]" b)]
                                    [:swap a b]
                                    (if (= "[oct]" b)
                                      [:oct]
                                      [:div 10])))))))))))
       first))

(defn apply-op
  [base op]
  (match op
    [:input n] (+ n (* 10 base))
    [:mult n] (* n base)
    [:div n] (quot base n)
    [:swap a b] (-> (str base)
                    (string/replace a b)
                    (->long))
    [:oct] (->long (Long/toOctalString base))))

(defn part1
  [input]
  (loop [steps 0
         attainable #{0}]
    (if (= steps 3)
      (reduce + 0 attainable)
      (recur (inc steps)
             (->> attainable
                  (mapcat (fn [base]
                            (map (partial apply-op base) input)))
                  set
                  (set/union attainable))))))

(defn part2
  [input]
  input)

(lib/check
  [part1 sample] 4268
  [part1 puzzle] 25131
  #_#_[part2 sample] 0
  #_#_[part2 puzzle] 0)
