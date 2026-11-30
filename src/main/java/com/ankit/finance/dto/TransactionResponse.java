package com.ankit.finance.dto;

import com.ankit.finance.model.Transaction;
import com.ankit.finance.model.TxnType;

import java.math.BigDecimal;
import java.time.LocalDate;

/** What the API returns for a transaction. */
public record TransactionResponse(
        Long id,
        String title,
        BigDecimal amount,
        TxnType type,
        LocalDate date,
        String category,
        String note) {

    public static TransactionResponse from(Transaction t) {
        return new TransactionResponse(
                t.getId(), t.getTitle(), t.getAmount(), t.getType(), t.getDate(), t.getCategory(), t.getNote());
    }
}
