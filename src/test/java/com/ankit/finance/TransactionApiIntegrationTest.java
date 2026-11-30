package com.ankit.finance;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end tests through every layer (controller, service, JPA, database).
 * Runs on H2 by default; CI also runs it on PostgreSQL with SPRING_PROFILES_ACTIVE=postgres.
 * Each test uses its own month in 2001 so the tests do not affect each other.
 */
@SpringBootTest(properties = "spring.sql.init.mode=never")
@AutoConfigureMockMvc
class TransactionApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void createReadUpdateAndDeleteATransaction() throws Exception {
        String location = create("Laptop repair", "1250.50", "EXPENSE", "2001-02-10", "Repairs");

        mockMvc.perform(get(location))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Laptop repair"))
                .andExpect(jsonPath("$.amount").value(1250.5));

        mockMvc.perform(put(location)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Laptop screen repair", "amount": 1800, "type": "EXPENSE",
                                 "date": "2001-02-11", "category": "Repairs"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Laptop screen repair"));

        mockMvc.perform(get(location))
                .andExpect(jsonPath("$.amount").value(1800.0))
                .andExpect(jsonPath("$.date").value("2001-02-11"));

        mockMvc.perform(delete(location))
                .andExpect(status().isNoContent());

        mockMvc.perform(get(location))
                .andExpect(status().isNotFound());
    }

    @Test
    void monthFilterAndSummaryOnlyCountThatMonth() throws Exception {
        create("Salary", "40000.00", "INCOME", "2001-03-01", "Salary");
        create("Rent", "12000.00", "EXPENSE", "2001-03-02", "Rent");
        create("Groceries", "3000.25", "EXPENSE", "2001-03-15", "Food");
        create("April rent", "12000.00", "EXPENSE", "2001-04-02", "Rent");

        mockMvc.perform(get("/api/transactions").param("month", "2001-03"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].title").value("Groceries"));

        mockMvc.perform(get("/api/transactions/summary").param("month", "2001-03"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalIncome").value(40000.0))
                .andExpect(jsonPath("$.totalExpense").value(15000.25))
                .andExpect(jsonPath("$.balance").value(24999.75))
                .andExpect(jsonPath("$.expenseByCategory.Rent").value(12000.0));
    }

    @Test
    void openApiDocsDescribeTheEndpoints() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/transactions']").exists());
    }

    /** POSTs a transaction and returns the Location header of the created resource. */
    private String create(String title, String amount, String type, String date, String category) throws Exception {
        String body = """
                {"title": "%s", "amount": %s, "type": "%s", "date": "%s", "category": "%s"}
                """.formatted(title, amount, type, date, category);
        return mockMvc.perform(post("/api/transactions").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getHeader("Location");
    }
}
