(ns rowmania.challenge-view-test
  (:require [clojure.test :refer [deftest is]]
            [rowmania.challenge-view :as cv]
            [rowmania.values :as v]))

(defn- date [s] (:ok (v/parse-iso-date s)))

(def challenge {:challenge/id (random-uuid) :challenge/name "Herbst"
                :challenge/start (date "2026-10-01") :challenge/end (date "2026-12-31")
                :challenge/target-distance 600000})
(def ada {:user/id (random-uuid) :user/name "Ada"})
(def bob {:user/id (random-uuid) :user/name "Bob"})

(defn- session [user day metres]
  {:session/date (date day) :session/distance metres :session/user user})

(deftest summarizes-totals-days-and-shares
  (let [summary (cv/summarize {:challenge challenge :participants [ada bob] :me-id (:user/id ada)
                               :today (date "2026-10-12")
                               :sessions [(session ada "2026-10-02" 10000)
                                          (session ada "2026-10-09" 5000)
                                          (session bob "2026-10-10" 5000)
                                          (session bob "2026-09-30" 99999)]}) ; außerhalb
        [first-member second-member] (:members summary)]
    (is (= 20000 (:total summary)))
    (is (= 12 (:days summary)))
    (is (= "Ada" (:name first-member)))
    (is (= [0 0 10000 10000 10000 10000 10000 10000 10000 15000 15000 15000 15000] (:daily first-member)))
    (is (= 0 (first (:daily second-member))))
    (is (= 5000 (last (:daily second-member))))
    (is (= [75 25] (map :share (:members summary))))
    (is (:me? first-member))))

(deftest lists-each-members-sessions-newest-first
  (let [summary (cv/summarize {:challenge challenge :participants [ada bob] :me-id (:user/id ada)
                               :today (date "2026-10-12")
                               :sessions [(session ada "2026-10-02" 10000)
                                          (session ada "2026-10-09" 5000)
                                          (session bob "2026-10-10" 5000)
                                          (session bob "2026-09-30" 99999)]}) ; außerhalb
        sessions-of (fn [member-name] (:sessions (first (filter #(= member-name (:name %)) (:members summary)))))]
    (is (= [{:date (date "2026-10-09") :metres 5000} {:date (date "2026-10-02") :metres 10000}]
           (sessions-of "Ada")))
    (is (= [{:date (date "2026-10-10") :metres 5000}] (sessions-of "Bob")))))

(deftest chart-starts-at-zero-on-the-first-day
  (let [summary (cv/summarize {:challenge challenge :participants [ada] :me-id (:user/id ada)
                               :today (date "2026-10-01")
                               :sessions [(session ada "2026-10-01" 7000)]})]
    (is (= 1 (:days summary)))
    (is (= [0 7000] (:daily (first (:members summary)))))))

(deftest labels-few-days-of-the-axis
  (let [ticks (cv/axis-ticks (date "2026-10-01") 12)]
    (is (= 0 (:day (first ticks))))
    (is (= (date "2026-10-01") (:date (first ticks))))
    (is (<= (count ticks) 6)))
  (is (= [0 1] (map :day (cv/axis-ticks (date "2026-10-01") 1))))
  (is (every? #(<= (count (cv/axis-ticks (date "2026-10-01") %)) 6) (range 1 400))))

(deftest chooses-requested-or-running-challenge
  (let [old (assoc challenge :challenge/id (random-uuid)
                   :challenge/start (date "2025-01-01") :challenge/end (date "2025-02-01"))]
    (is (= old (cv/choose-challenge [challenge old] (date "2026-11-01") (:challenge/id old))))
    (is (= challenge (cv/choose-challenge [old challenge] (date "2026-11-01") nil)))
    (is (nil? (cv/choose-challenge [] (date "2026-11-01") nil)))))
