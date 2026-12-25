(defn c1 [alphabet n]
  (let [letters (distinct alphabet)
        extend-prefix (fn [result prefix]
                        (let [last-letter (peek prefix)
                              choices (remove #(= last-letter %) letters)]
                          (into result (map #(conj prefix %) choices))))]
    (map #(apply str %)
         (reduce (fn [prefixes _]
                   (reduce extend-prefix [] prefixes))
                 [[]]
                 (range n)))))
