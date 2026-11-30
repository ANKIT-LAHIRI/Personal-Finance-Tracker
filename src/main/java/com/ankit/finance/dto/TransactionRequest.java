package com.ankit.finance.dto;

import com.ankit.finance.model.TxnType;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Body of POST and PUT requests. The API never binds JSON straight onto the entity,
 * so clients cannot set fields like id or createdAt themselves.
 * If date is left out, the service uses today's date.
 */
public record TransactionRequest(

        @NotBlank(message = "Title is required")
        @Size(max = 100, message = "Title must be at most 100 characters")
        String title,

        @NotNull(message = "Amount is required")
        @Positive(message = "Amount must be greater than 0")
        @Digits(integer = 10, fraction = 2, message = "Amount can have at most 2 decimal places")
        BigDecimal amount,

        @NotNull(message = "Type is required (INCOME or EXPENSE)")
        TxnType type,

        LocalDate date,

        @Size(max = 50, message = "Category must be at most 50 characters")
        String category,

        @Size(max = 500, message = "Note must be at most 500 characters")
        String note) {
}
