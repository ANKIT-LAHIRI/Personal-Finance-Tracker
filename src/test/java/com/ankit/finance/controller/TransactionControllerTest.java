package com.ankit.finance.controller;

import com.ankit.finance.dto.TransactionRequest;
import com.ankit.finance.dto.TransactionResponse;
import com.ankit.finance.exception.TransactionNotFoundException;
import com.ankit.finance.model.TxnType;
import com.ankit.finance.service.TransactionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Web-layer tests: routing, status codes, validation and error format, with the service mocked. */
@WebMvcTest(TransactionController.class)
class TransactionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TransactionService service;

    @Test
    void createReturns201WithALocationHeader() throws Exception {
        when(service.create(any(TransactionRequest.class))).thenReturn(new TransactionResponse(
                5L, "Groceries", new BigDecimal("450.00"), TxnType.EXPENSE, LocalDate.of(2025, 11, 4), "Food", null));

        mockMvc.perform(post("/api/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Groceries", "amount": 450.00, "type": "EXPENSE",
                                 "date": "2025-11-04", "category": "Food"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/transactions/5")))
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.title").value("Groceries"))
                .andExpect(jsonPath("$.date").value("2025-11-04"));
    }

    @Test
    void createRejectsInvalidFieldsWithA400ListingEachError() throws Exception {
        mockMvc.perform(post("/api/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": " ", "amount": -5}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation failed"))
                .andExpect(jsonPath("$.errors.title").value("Title is required"))
                .andExpect(jsonPath("$.errors.amount").value("Amount must be greater than 0"))
                .andExpect(jsonPath("$.errors.type").value("Type is required (INCOME or EXPENSE)"));

        verifyNoInteractions(service);
    }

    @Test
    void unknownTypeInTheBodyReturns400() throws Exception {
        mockMvc.perform(post("/api/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Rent", "amount": 100, "type": "SALARY"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Malformed request body"));
    }

    @Test
    void getReturnsA404ProblemDetailWhenTheTransactionIsMissing() throws Exception {
        when(service.findById(99L)).thenThrow(new TransactionNotFoundException(99L));

        mockMvc.perform(get("/api/transactions/99"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Transaction not found"))
                .andExpect(jsonPath("$.detail").value("Transaction with id 99 was not found"));
    }

    @Test
    void nonNumericIdReturns400() throws Exception {
        mockMvc.perform(get("/api/transactions/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Invalid parameter"));
    }

    @Test
    void listPassesTheParsedMonthToTheService() throws Exception {
        when(service.findAll(YearMonth.of(2025, 11))).thenReturn(List.of());

        mockMvc.perform(get("/api/transactions").param("month", "2025-11"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());

        verify(service).findAll(YearMonth.of(2025, 11));
    }

    @Test
    void listRejectsAMonthInTheWrongFormat() throws Exception {
        mockMvc.perform(get("/api/transactions").param("month", "11-2025"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Invalid month"));

        verifyNoInteractions(service);
    }

    @Test
    void deleteReturns204() throws Exception {
        mockMvc.perform(delete("/api/transactions/3"))
                .andExpect(status().isNoContent());

        verify(service).delete(3L);
    }
}
