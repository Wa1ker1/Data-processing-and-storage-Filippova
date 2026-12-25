(require '[clojure.test :refer [deftest is]])

(defn prime-numbers []
  (letfn [(sieve [candidate composites]
            (lazy-seq
              (loop [candidate candidate
                     composites composites]
                (if-let [steps (get composites candidate)]
                  (recur (+' candidate 2)
                         (reduce (fn [schedule step]
                                   (update schedule (+' candidate step) (fnil conj []) step))
                                 (dissoc composites candidate)
                                 steps))
                  (cons candidate
                        (sieve (+' candidate 2)
                               (assoc composites
                                      (*' candidate candidate)
                                      [(*' 2 candidate)])))))))]
    (cons 2 (sieve 3 {}))))

(deftest test-prime-numbers
  (let [primes (prime-numbers)]
    (is (= 2 (first primes)))
    (is (= [101 103 107 109 113 127]
           (->> primes
                (drop-while #(< % 100))
                (take-while #(< % 130)))))
    (is (= 168 (count (take-while #(< % 1000) primes))))))
