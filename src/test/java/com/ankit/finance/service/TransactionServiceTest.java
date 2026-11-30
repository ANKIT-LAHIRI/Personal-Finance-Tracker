package com.ankit.finance.service;

import com.ankit.finance.dto.SummaryResponse;
import com.ankit.finance.dto.TransactionRequest;
import com.ankit.finance.dto.TransactionResponse;
import com.ankit.finance.exception.TransactionNotFoundException;
import com.ankit.finance.model.Transaction;
import com.ankit.finance.model.TxnType;
import com.ankit.finance.repository.TransactionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.entry;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Unit tests for the business logic, with the repository mocked out. */
@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    @Mock
    private TransactionRepository repository;

    @InjectMocks
    private TransactionService service;

    @Test
    void summarizeAddsUpIncomeAndExpensesAndGroupsSpendingByCategory() {
        YearMonth month = YearMonth.of(2025, 11);
        when(repository.findByDateBetweenOrderByDateDescIdDesc(month.atDay(1), month.atEndOfMonth()))
                .thenReturn(List.of(
                        transaction("Salary", "30000.00", TxnType.INCOME, "Salary"),
                        transaction("Rent", "9000.00", TxnType.EXPENSE, "Rent"),
                        transaction("Groceries", "2350.50", TxnType.EXPENSE, "Food"),
                        transaction("Dinner", "860.00", TxnType.EXPENSE, "Food"),
                        transaction("Snacks", "40.25", TxnType.EXPENSE, null)));

        SummaryResponse summary = service.summarize(month);

        assertThat(summary.period()).isEqualTo("2025-11");
        assertThat(summary.totalIncome()).isEqualByComparingTo("30000.00");
        assertThat(summary.totalExpense()).isEqualByComparingTo("12250.75");
        assertThat(summary.balance()).isEqualByComparingTo("17749.25");
        assertThat(summary.transactionCount()).isEqualTo(5);
        assertThat(summary.expenseByCategory()).containsExactly(
                entry("Rent", new BigDecimal("9000.00")),
                entry("Food", new BigDecimal("3210.50")),
                entry("Uncategorized", new BigDecimal("40.25")));
    }

    @Test
    void summarizeWithoutAMonthCoversAllTransactions() {
        when(repository.findAllByOrderByDateDescIdDesc()).thenReturn(List.of());

        SummaryResponse summary = service.summarize(null);

        assertThat(summary.period()).isEqualTo("all");
        assertThat(summary.balance()).isEqualByComparingTo("0");
        assertThat(summary.expenseByCategory()).isEmpty();
    }

    @Test
    void createUsesTodayWhenNoDateIsGivenAndTrimsText() {
        when(repository.save(any(Transaction.class))).thenAnswer(invocation -> invocation.getArgument(0));
        TransactionRequest request = new TransactionRequest(
                "  Groceries ", new BigDecimal("450.00"), TxnType.EXPENSE, null, "   ", " weekly ");

        TransactionResponse created = service.create(request);

        assertThat(created.title()).isEqualTo("Groceries");
        assertThat(created.date()).isEqualTo(LocalDate.now());
        assertThat(created.category()).isNull();
        assertThat(created.note()).isEqualTo("weekly");
    }

    @Test
    void updateChangesTheManagedEntityWithoutCallingSave() {
        Transaction existing = transaction("Old title", "100.00", TxnType.EXPENSE, "Misc");
        when(repository.findById(7L)).thenReturn(Optional.of(existing));
        TransactionRequest request = new TransactionRequest(
                "New title", new BigDecimal("250.00"), TxnType.INCOME, LocalDate.of(2025, 11, 3), "Gift", null);

        TransactionResponse updated = service.update(7L, request);

        assertThat(updated.title()).isEqualTo("New title");
        assertThat(existing.getAmount()).isEqualByComparingTo("250.00");
        assertThat(existing.getType()).isEqualTo(TxnType.INCOME);
        verify(repository, never()).save(any());
    }

    @Test
    void findByIdThrowsWhenTheTransactionDoesNotExist() {
        when(repository.findById(42L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(42L))
                .isInstanceOf(TransactionNotFoundException.class)
                .hasMessageContaining("42");
    }

    @Test
    void deleteThrowsAndDeletesNothingWhenTheTransactionDoesNotExist() {
        when(repository.existsById(42L)).thenReturn(false);

        assertThatThrownBy(() -> service.delete(42L)).isInstanceOf(TransactionNotFoundException.class);
        verify(repository, never()).deleteById(any());
    }

    private static Transaction transaction(String title, String amount, TxnType type, String category) {
        return new Transaction(title, new BigDecimal(amount), type, LocalDate.of(2025, 11, 10), category, null);
    }
}
