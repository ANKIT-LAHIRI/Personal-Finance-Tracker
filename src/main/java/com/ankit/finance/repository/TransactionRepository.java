package com.ankit.finance.repository;

import com.ankit.finance.model.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

/**
 * Spring Data JPA generates the implementation at runtime.
 * The first two methods are derived queries (SQL built from the method name);
 * the last one is a hand-written JPQL query.
 */
@Repository
public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    List<Transaction> findAllByOrderByDateDescIdDesc();

    List<Transaction> findByDateBetweenOrderByDateDescIdDesc(LocalDate start, LocalDate end);

    @Query("SELECT DISTINCT t.category FROM Transaction t "
            + "WHERE t.category IS NOT NULL AND t.category <> '' ORDER BY t.category")
    List<String> findDistinctCategories();
}
