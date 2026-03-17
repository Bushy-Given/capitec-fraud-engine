package com.capitec.fraudengine.api;

import com.capitec.fraudengine.api.dto.request.TransactionRequest;
import com.capitec.fraudengine.domain.enums.TransactionChannel;
import com.capitec.fraudengine.domain.enums.TransactionType;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class TransactionControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void submitTransaction_shouldReturn201_forCleanTransaction() throws Exception {
        TransactionRequest request = new TransactionRequest(
                "TXN-IT-001",
                "CUST-IT-001",
                "ACC-IT-001",
                new BigDecimal("250.00"),
                "ZAR",
                "MERCHANT-IT-001",
                "Pick n Pay Greenpoint",
                "GROCERY",
                TransactionType.DEBIT,
                TransactionChannel.POS,
                "ZA",
                null,
                OffsetDateTime.now().withHour(14)
        );

        mockMvc.perform(post("/api/v1/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.transaction.reference").value("TXN-IT-001"))
                .andExpect(jsonPath("$.flagged").value(false));
    }

    @Test
    void submitTransaction_shouldFlag_largeAmount() throws Exception {
        TransactionRequest request = new TransactionRequest(
                "TXN-IT-LARGE-001",
                "CUST-IT-002",
                "ACC-IT-002",
                new BigDecimal("99000.00"),
                "ZAR",
                null,
                null,
                null,
                TransactionType.DEBIT,
                TransactionChannel.ONLINE,
                "ZA",
                null,
                OffsetDateTime.now().withHour(14)
        );

        mockMvc.perform(post("/api/v1/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.flagged").value(true))
                .andExpect(jsonPath("$.alertId").isNotEmpty());
    }

    @Test
    void submitTransaction_shouldReturn409_forDuplicateReference() throws Exception {
        TransactionRequest request = new TransactionRequest(
                "TXN-IT-DUP-001",
                "CUST-IT-003",
                "ACC-IT-003",
                new BigDecimal("100.00"),
                "ZAR",
                null, null, null,
                TransactionType.DEBIT,
                TransactionChannel.POS,
                "ZA", null,
                OffsetDateTime.now()
        );

        mockMvc.perform(post("/api/v1/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict());
    }

    @Test
    void submitTransaction_shouldReturn400_missingRequiredFields() throws Exception {
        String invalidJson = """
                {
                  "customerId": "CUST-001",
                  "amount": 100.00
                }
                """;

        mockMvc.perform(post("/api/v1/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation Error"));
    }

    @Test
    void getTransaction_shouldReturn404_forUnknownId() throws Exception {
        mockMvc.perform(get("/api/v1/transactions/00000000-0000-0000-0000-000000000000"))
                .andExpect(status().isNotFound());
    }

    @Test
    void getStatistics_shouldReturn200() throws Exception {
        mockMvc.perform(get("/api/v1/fraud-alerts/statistics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalAlerts").isNumber())
                .andExpect(jsonPath("$.openAlerts").isNumber());
    }

    @Test
    void getRules_shouldReturnAllRules() throws Exception {
        mockMvc.perform(get("/api/v1/rules"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(6));
    }
}
