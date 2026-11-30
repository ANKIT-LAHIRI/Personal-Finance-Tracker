package com.ankit.finance.controller;

import com.ankit.finance.dto.SummaryResponse;
import com.ankit.finance.dto.TransactionRequest;
import com.ankit.finance.dto.TransactionResponse;
import com.ankit.finance.service.TransactionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.time.YearMonth;
import java.util.List;

/** REST endpoints for transactions. All business logic lives in TransactionService. */
@RestController
@RequestMapping("/api/transactions")
public class TransactionController {

    private final TransactionService service;

    public TransactionController(TransactionService service) {
        this.service = service;
    }

    /** GET /api/transactions?month=2025-11 (month is optional) */
    @GetMapping
    public List<TransactionResponse> list(@RequestParam(required = false) String month) {
        return service.findAll(parseMonth(month));
    }

    /** GET /api/transactions/summary?month=2025-11 (month is optional) */
    @GetMapping("/summary")
    public SummaryResponse summary(@RequestParam(required = false) String month) {
        return service.summarize(parseMonth(month));
    }

    /** GET /api/transactions/categories: categories already used, for autocomplete */
    @GetMapping("/categories")
    public List<String> categories() {
        return service.findCategories();
    }

    @GetMapping("/{id}")
    public TransactionResponse get(@PathVariable Long id) {
        return service.findById(id);
    }

    /** Returns 201 Created with a Location header pointing at the new transaction. */
    @PostMapping
    public ResponseEntity<TransactionResponse> create(@Valid @RequestBody TransactionRequest request,
                                                      UriComponentsBuilder uriBuilder) {
        TransactionResponse created = service.create(request);
        URI location = uriBuilder.path("/api/transactions/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{id}")
    public TransactionResponse update(@PathVariable Long id, @Valid @RequestBody TransactionRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }

    /** "2025-11" becomes YearMonth 2025-11; null or blank means "no month filter". */
    private static YearMonth parseMonth(String month) {
        return (month == null || month.isBlank()) ? null : YearMonth.parse(month.trim());
    }
}
