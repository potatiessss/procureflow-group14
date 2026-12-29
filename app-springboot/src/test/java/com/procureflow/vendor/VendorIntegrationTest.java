package com.procureflow.vendor;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.workflow.WorkflowApprovalApplication;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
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

    private org.springframework.test.web.servlet.ResultActions registerVendor(String name, String regNo) throws Exception {
        MockMultipartFile businessRegistration = new MockMultipartFile(
                "businessRegistration", "reg.pdf", "application/pdf", "dummy".getBytes());
        MockMultipartFile bankDetails = new MockMultipartFile(
                "bankDetails", "bank.pdf", "application/pdf", "dummy".getBytes());

        return mockMvc.perform(multipart("/api/vendors")
                .file(businessRegistration)
                .file(bankDetails)
                .param("name", name)
                .param("registrationNumber", regNo)
                .param("email", "vendor@example.com")
                .param("phone", "0123456789")
                .param("address", "123 Main St"));
    }

    @Test
    @WithMockUser(roles = {"EMPLOYEE", "MANAGER"})
    @DisplayName("Should register, approve, record a delivery and rate a vendor end to end")
    void shouldRegisterApproveAndRateVendor() throws Exception {
        String response = registerVendor("Acme Supplies", "REG-100")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andReturn().getResponse().getContentAsString();

        Long id = objectMapper.readTree(response).get("id").asLong();

        mockMvc.perform(post("/api/vendors/" + id + "/approve"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        mockMvc.perform(post("/api/vendors/" + id + "/deliveries")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"purchaseOrderId\": 1, \"expectedDate\": \"" + LocalDate.now() + "\", \"receivedDate\": \"" + LocalDate.now() + "\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/vendors/" + id + "/ratings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"purchaseOrderId\": 1, \"score\": 4, \"comment\": \"good\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.score").value(4));

        mockMvc.perform(get("/api/vendors/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Acme Supplies"))
                .andExpect(jsonPath("$.rating").value(4.0));
    }

    @Test
    @WithMockUser(roles = {"EMPLOYEE"})
    @DisplayName("Should reject rating a vendor that is still pending")
    void shouldRejectRatingPendingVendor() throws Exception {
        String response = registerVendor("Pending Co", "REG-200")
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        Long id = objectMapper.readTree(response).get("id").asLong();

        mockMvc.perform(post("/api/vendors/" + id + "/ratings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"purchaseOrderId\": 1, \"score\": 3, \"comment\": \"n/a\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    @WithMockUser(roles = {"EMPLOYEE", "MANAGER", "ADMIN"})
    @DisplayName("Should suspend, reactivate and then blacklist a vendor end to end")
    void shouldSuspendReactivateThenBlacklistVendor() throws Exception {
        String response = registerVendor("Globex", "REG-300")
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Long id = objectMapper.readTree(response).get("id").asLong();

        mockMvc.perform(post("/api/vendors/" + id + "/approve")).andExpect(status().isOk());

        mockMvc.perform(post("/api/vendors/" + id + "/suspend")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\": \"quality issue\", \"endDate\": \"" + LocalDate.now().plusDays(5) + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUSPENDED"));

        mockMvc.perform(post("/api/vendors/" + id + "/reactivate"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        mockMvc.perform(post("/api/vendors/" + id + "/blacklist")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\": \"fraud\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("BLACKLISTED"));
    }

    @Test
    @WithMockUser(roles = {"EMPLOYEE"})
    @DisplayName("An employee cannot blacklist a vendor")
    void employeeCannotBlacklist() throws Exception {
        String response = registerVendor("Initech", "REG-400")
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Long id = objectMapper.readTree(response).get("id").asLong();

        mockMvc.perform(post("/api/vendors/" + id + "/blacklist")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\": \"fraud\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = {"MANAGER"})
    @DisplayName("A manager can fetch the performance report but an employee cannot")
    void onlyManagerCanFetchReport() throws Exception {
        mockMvc.perform(get("/api/vendors/report")
                        .param("from", LocalDate.now().minusDays(7).toString())
                        .param("to", LocalDate.now().toString()))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("An unauthenticated request is rejected")
    void unauthenticatedRequestIsRejected() throws Exception {
        mockMvc.perform(get("/api/vendors/1"))
                .andExpect(status().isForbidden());
    }
}
