package com.procureflow.vendor;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.workflow.WorkflowApprovalApplication;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Exercises the full controller -> service -> JPA repository chain for the
 * Vendor module, backed by the "test" profile's H2 database (see
 * application.yml) so it runs without PostgreSQL/Docker.
 */
@SpringBootTest(classes = WorkflowApprovalApplication.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("Vendor Integration Tests")
class VendorIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    @Test
    @DisplayName("Should register, approve and rate a vendor end to end")
    void shouldRegisterApproveAndRateVendor() throws Exception {
        VendorRequest request = new VendorRequest("Acme Supplies", "REG-100", "acme@example.com", "0123456789");

        String response = mockMvc.perform(post("/api/vendors")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andReturn().getResponse().getContentAsString();

        Long id = objectMapper.readTree(response).get("id").asLong();

        mockMvc.perform(post("/api/vendors/" + id + "/approve"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        mockMvc.perform(post("/api/vendors/" + id + "/rate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"score\": 4}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rating").value(4.0));

        mockMvc.perform(get("/api/vendors/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Acme Supplies"));
    }

    @Test
    @DisplayName("Should reject rating a vendor that is still pending")
    void shouldRejectRatingPendingVendor() throws Exception {
        VendorRequest request = new VendorRequest("Pending Co", "REG-200", "pending@example.com", "0199999999");

        String response = mockMvc.perform(post("/api/vendors")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        Long id = objectMapper.readTree(response).get("id").asLong();

        mockMvc.perform(post("/api/vendors/" + id + "/rate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"score\": 3}"))
                .andExpect(status().isConflict());
    }
}
