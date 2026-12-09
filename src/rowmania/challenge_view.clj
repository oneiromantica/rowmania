(ns rowmania.challenge-view
  "Rein: aus Challenge, Teilnehmern und Sessions entsteht die Übersicht."
  (:require [rowmania.values :as values]))

(def palette ["#e98fa8" "#5aa89d" "#9a86c2" "#f6b99a"])

(def ^:private day-ms (* 24 60 60 1000))

(defn- running? [today {:challenge/keys [start end]}]
  (and (not (pos? (compare start today))) (not (neg? (compare end today)))))

(defn choose-challenge
  "Die angeforderte Challenge, sonst eine laufende (die zuletzt begonnene), sonst die jüngste."
  [challenges today requested-id]
  (or (some #(when (= requested-id (:challenge/id %)) %) challenges)
      (last (sort-by (juxt (partial running? today) :challenge/start) challenges))))

(defn- day-index [start date]
  (quot (- (.getTime ^java.util.Date date) (.getTime ^java.util.Date start)) day-ms))

(defn- within? [{:challenge/keys [start end]} date]
  (and (not (neg? (compare date start))) (not (pos? (compare date end)))))

(defn- frequencies-by-day [start sessions]
  (reduce (fn [acc {:session/keys [date distance]}]
            (update acc (day-index start date) (fnil + 0) distance))
          {}
          sessions))

(defn- daily-totals
  "Kumulierte Meter: 0 am Start, dann je Tag der Stand am Tagesende (`days` + 1 Werte)."
  [start days sessions]
  (let [per-day (frequencies-by-day start sessions)]
    (vec (reductions + 0 (map #(get per-day % 0) (range days))))))

(def ^:private tick-spacings [1 2 5 7 14 28 56 112 224 448])
(def ^:private max-tick-intervals 5)

(defn axis-ticks
  "Beschriftete Tage der x-Achse: der Start und danach in gleichmäßigem Abstand,
  höchstens `max-tick-intervals` + 1 Marken. Tag i liegt i Tage nach `start`."
  [start days]
  (let [spacing (first (filter #(<= (quot days %) max-tick-intervals) tick-spacings))]
    (vec (for [i (range 0 (inc days) (or spacing 448))]
           {:day i :date (java.util.Date. (+ (.getTime ^java.util.Date start) (* i day-ms)))}))))

(defn- newest-first
  "Einzelleistungen als {:date :metres}, jüngste zuerst."
  [sessions]
  (->> sessions
       (sort-by :session/date #(compare %2 %1))
       (mapv (fn [{:session/keys [date distance]}] {:date date :metres distance}))))

(defn summarize
  [{:keys [challenge participants sessions today me-id]}]
  (let [{:challenge/keys [start end]} challenge
        counted  (filter #(within? challenge (:session/date %)) sessions)
        by-user  (group-by (comp :user/id :session/user) counted)
        days     (max 1 (inc (day-index start (if (neg? (compare today end)) today end))))
        colours  (zipmap (map :user/id (sort-by :user/name participants)) (cycle palette))
        members  (for [{:user/keys [id name]} participants
                       :let [own (get by-user id [])]]
                   {:id id :name name :me? (= id me-id) :colour (colours id)
                    :metres (transduce (map :session/distance) + 0 own)
                    :daily (daily-totals start days own)
                    :sessions (newest-first own)})
        total    (transduce (map :metres) + 0 members)]
    {:name    (:challenge/name challenge)
     :period  (values/format-period start end)
     :goal    (:challenge/target-distance challenge)
     :total   total
     :days    days
     :ticks   (axis-ticks start days)
     :members (->> members
                   (map #(assoc % :share (if (pos? total) (Math/round (* 100.0 (/ (:metres %) total))) 0)))
                   (sort-by (juxt (comp - :metres) :name)))}))
