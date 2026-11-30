package com.ankit.finance;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import java.time.YearMonth;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Starts the app with its default settings and checks that data.sql loads the demo rows. */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:sampledata;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class SampleDataTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void sampleDataFillsTheCurrentAndPreviousMonth() throws Exception {
        String thisMonth = YearMonth.now().toString();
        String lastMonth = YearMonth.now().minusMonths(1).toString();

        mockMvc.perform(get("/api/transactions/summary").param("month", thisMonth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.transactionCount").value(8))
                .andExpect(jsonPath("$.totalIncome").value(36500.0))
                .andExpect(jsonPath("$.totalExpense").value(15449.5));

        mockMvc.perform(get("/api/transactions").param("month", lastMonth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }
}
