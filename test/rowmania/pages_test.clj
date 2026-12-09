(ns rowmania.pages-test
  (:require [clojure.string :as str]
            [clojure.test :refer [deftest is]]
            [rowmania.pages :as pages]
            [rowmania.values :as v]))

(deftest login-page-escapes-input
  (let [html (pages/login-page {:error "<b>x</b>" :name "\"><script>"})]
    (is (not (str/includes? html "<script>")))
    (is (not (str/includes? html "<b>x</b>")))))

(deftest empty-states
  (is (str/includes? (pages/challenge-page {:summary nil}) "keiner Challenge"))
  (is (str/includes? (pages/sessions-page {:selected nil}) "keiner Challenge")))

(deftest challenge-page-lists-sessions-per-member
  (let [date    #(:ok (v/parse-iso-date %))
        member  (fn [name sessions]
                  {:id name :name name :me? false :colour "#e98fa8" :share 50
                   :metres (reduce + (map :metres sessions)) :daily [0 0] :sessions sessions})
        summary {:name "Herbst" :period "x" :goal 600000 :total 12500 :days 1 :ticks []
                 :members [(member "Ada" [{:date (date "2026-10-09") :metres 6500}
                                          {:date (date "2026-10-02") :metres 6000}])
                           (member "Bob" [])]}
        html    (pages/challenge-page {:summary summary :challenge-id (random-uuid)})]
    (is (str/includes? html "2 Sessions"))
    (is (str/includes? html "0 Sessions"))
    (is (str/includes? html "Fr, 9. Oktober"))
    (is (str/includes? html "6,5 km"))
    (is (str/includes? (pages/challenge-page {:summary (assoc summary :members [(member "Cy" [{:date (date "2026-10-09") :metres 1000}])]) :challenge-id (random-uuid)})
                       "1 Session<"))))
