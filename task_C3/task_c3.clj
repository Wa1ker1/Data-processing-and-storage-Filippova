(ns task-c3
  (:require [clojure.test :refer [deftest is run-tests]]))

(defn pfilter
  ([pred coll]
   (pfilter pred coll 100 4))
  ([pred coll block-size parallelism]
   (when-not (pos-int? block-size)
     (throw (IllegalArgumentException. "block-size must be a positive integer")))
   (when-not (pos-int? parallelism)
     (throw (IllegalArgumentException. "parallelism must be a positive integer")))

   (letfn [(process-batches [batches]
             (lazy-seq
               (when-let [batches (seq batches)]
                 (let [jobs (mapv (fn [block] (future (filterv pred block)))
                                  (first batches))]
                   (concat (mapcat deref jobs)
                           (process-batches (rest batches)))))))]
     (process-batches (partition-all parallelism
                                     (partition-all block-size coll))))))

(deftest finite-input
  (is (= [2 4 6 8 10] (pfilter even? (range 1 11))))
  (let [numbers (range 103)]
    (is (= (filter even? numbers) (pfilter even? numbers 10 4))))
  (is (empty? (pfilter odd? []))))

(deftest infinite-input
  (is (= [0 2 4 6 8 10 12 14 16 18]
         (take 10 (pfilter even? (range) 5 2)))))

(deftest lazy-processing
  (let [calls (atom 0)
        pred (fn [n]
               (swap! calls inc)
               (even? n))
        result (pfilter pred (range) 5 2)]
    (is (zero? @calls))
    (is (= 0 (first result)))
    (is (<= 1 @calls 10))))

(deftest invalid-settings
  (is (thrown? IllegalArgumentException (pfilter even? [1 2 3] 0 2)))
  (is (thrown? IllegalArgumentException (pfilter even? [1 2 3] 5 0))))

(defn timer-even [n]
  (Thread/sleep 10)
  (even? n))

(try
  (let [{:keys [fail error]} (run-tests)]
    (when (pos? (+ fail error))
      (throw (ex-info "Тесты не прошли" {:fail fail :error error}))))
  (println "\nОбычный filter")
  (time (doall (filter timer-even (range 100))))
  (println "Параллельный pfilter")
  (time (doall (pfilter timer-even (range 100) 10 4)))
  (finally (shutdown-agents)))
