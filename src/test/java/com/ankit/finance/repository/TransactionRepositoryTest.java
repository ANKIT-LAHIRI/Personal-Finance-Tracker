package com.ankit.finance.repository;

import com.ankit.finance.model.Transaction;
import com.ankit.finance.model.TxnType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Runs the real queries against an in-memory database; each test is rolled back afterwards. */
@DataJpaTest(properties = "spring.sql.init.mode=never")
class TransactionRepositoryTest {

    @Autowired
    private TransactionRepository repository;

    @Test
    void derivedQueryReturnsOnlyTheDateRangeNewestFirst() {
        repository.saveAll(List.of(
                expense("October rent", "2025-10-31", "Rent"),
                expense("Groceries", "2025-11-03", "Food"),
                expense("Movie", "2025-11-20", "Fun"),
                expense("December rent", "2025-12-01", "Rent")));

        List<Transaction> november = repository.findByDateBetweenOrderByDateDescIdDesc(
                LocalDate.of(2025, 11, 1), LocalDate.of(2025, 11, 30));

        assertThat(november).extracting(Transaction::getTitle).containsExactly("Movie", "Groceries");
    }

    @Test
    void jpqlQueryListsEachCategoryOnceInAlphabeticalOrder() {
        repository.saveAll(List.of(
                expense("Groceries", "2025-11-03", "Food"),
                expense("Dinner", "2025-11-04", "Food"),
                expense("Rent", "2025-11-01", "Rent"),
                expense("Misc", "2025-11-05", null)));

        assertThat(repository.findDistinctCategories()).containsExactly("Food", "Rent");
    }

    @Test
    void savingSetsTheIdAndCreationTimestamp() {
        Transaction saved = repository.saveAndFlush(expense("Coffee", "2025-11-02", "Food"));

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getCreatedAt()).isNotNull();
    }

    private static Transaction expense(String title, String date, String category) {
        return new Transaction(title, new BigDecimal("100.00"), TxnType.EXPENSE, LocalDate.parse(date), category, null);
    }
}
