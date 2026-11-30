package com.ankit.finance.service;

import com.ankit.finance.dto.SummaryResponse;
import com.ankit.finance.dto.TransactionRequest;
import com.ankit.finance.dto.TransactionResponse;
import com.ankit.finance.exception.TransactionNotFoundException;
import com.ankit.finance.model.Transaction;
import com.ankit.finance.model.TxnType;
import com.ankit.finance.repository.TransactionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Business logic between the controller and the repository.
 * Reads run in read-only transactions; methods that change data override that.
 */
@Service
@Transactional(readOnly = true)
public class TransactionService {

    static final String UNCATEGORIZED = "Uncategorized";

    private final TransactionRepository repository;

    // Constructor injection: Spring passes in the repository, and the field can stay final
    public TransactionService(TransactionRepository repository) {
        this.repository = repository;
    }

    /** All transactions, newest first; only those in the given month if month is not null. */
    public List<TransactionResponse> findAll(YearMonth month) {
        return transactionsIn(month).stream()
                .map(TransactionResponse::from)
                .toList();
    }

    public TransactionResponse findById(Long id) {
        return TransactionResponse.from(getExisting(id));
    }

    public List<String> findCategories() {
        return repository.findDistinctCategories();
    }

    @Transactional
    public TransactionResponse create(TransactionRequest request) {
        Transaction transaction = new Transaction();
        copyFields(request, transaction);
        return TransactionResponse.from(repository.save(transaction));
    }

    @Transactional
    public TransactionResponse update(Long id, TransactionRequest request) {
        Transaction transaction = getExisting(id);
        copyFields(request, transaction);
        // No save() call needed: the entity is managed, so Hibernate's dirty checking
        // writes the changes to the database when this transaction commits.
        return TransactionResponse.from(transaction);
    }

    @Transactional
    public void delete(Long id) {
        if (!repository.existsById(id)) {
            throw new TransactionNotFoundException(id);
        }
        repository.deleteById(id);
    }

    /** Income, expense and balance totals, plus spending per category (largest first). */
    public SummaryResponse summarize(YearMonth month) {
        List<Transaction> transactions = transactionsIn(month);

        BigDecimal income = total(transactions, TxnType.INCOME);
        BigDecimal expense = total(transactions, TxnType.EXPENSE);

        Map<String, BigDecimal> expenseByCategory = transactions.stream()
                .filter(t -> t.getType() == TxnType.EXPENSE)
                .collect(Collectors.groupingBy(TransactionService::categoryOf,
                        Collectors.reducing(BigDecimal.ZERO, Transaction::getAmount, BigDecimal::add)))
                .entrySet().stream()
                .sorted(Map.Entry.<String, BigDecimal>comparingByValue(Comparator.reverseOrder())
                        .thenComparing(Map.Entry.comparingByKey()))
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue,
                        (first, second) -> first, LinkedHashMap::new));

        String period = (month == null) ? "all" : month.toString();
        return new SummaryResponse(period, income, expense, income.subtract(expense),
                transactions.size(), expenseByCategory);
    }

    private List<Transaction> transactionsIn(YearMonth month) {
        if (month == null) {
            return repository.findAllByOrderByDateDescIdDesc();
        }
        return repository.findByDateBetweenOrderByDateDescIdDesc(month.atDay(1), month.atEndOfMonth());
    }

    private Transaction getExisting(Long id) {
        return repository.findById(id).orElseThrow(() -> new TransactionNotFoundException(id));
    }

    private static void copyFields(TransactionRequest request, Transaction transaction) {
        transaction.setTitle(request.title().trim());
        transaction.setAmount(request.amount());
        transaction.setType(request.type());
        transaction.setDate(request.date() != null ? request.date() : LocalDate.now());
        transaction.setCategory(blankToNull(request.category()));
        transaction.setNote(blankToNull(request.note()));
    }

    private static BigDecimal total(List<Transaction> transactions, TxnType type) {
        return transactions.stream()
                .filter(t -> t.getType() == type)
                .map(Transaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static String categoryOf(Transaction transaction) {
        String category = transaction.getCategory();
        return (category == null || category.isBlank()) ? UNCATEGORIZED : category;
    }

    private static String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
