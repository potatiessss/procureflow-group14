package com.procureflow.purchasing;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.procureflow.workflow.WorkflowService;
import com.workflow.WorkflowApprovalApplication;
import com.workflow.dto.response.UserResponse;
import com.workflow.service.UserService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(classes = WorkflowApprovalApplication.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@WithMockUser(username = "employee02", roles = "EMPLOYEE")
class PurchasingIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper mapper;
    @Autowired private EntityManager entityManager;
    @Autowired private PurchasingService purchasing;

    // Keep the Purchasing controller, service, JPA adapter and H2 database real.
    @MockBean private UserService users;
    @MockBean private WorkflowService workflow;

    @BeforeEach
    void setUp() {
        when(users.getUserByUsername("employee02")).thenReturn(new UserResponse(
                42L, "employee02", "employee02@example.com",
                "Test Employee", "EMPLOYEE", true, null));
        purchasing.createBudget("TEST-M2", new BigDecimal("10000.00"));
    }

    private String request(int quantity) throws Exception {
        return mapper.writeValueAsString(Map.of(
                "department", "TEST-M2",
                "itemName", "Laptop",
                "quantity", quantity,
                "estimatedUnitPrice", new BigDecimal("2500.00")));
    }

    // UC2.1 - Save the requisition and link the workflow request.
    @Test
    void submitRequisitionPersistsApprovalLink() throws Exception {
        when(workflow.startApproval(eq("PURCHASE_REQUISITION"), anyLong(),
                any(BigDecimal.class), eq("TEST-M2"), eq("employee02")))
                .thenReturn(9001L);

        String response = mockMvc.perform(post("/api/purchasing/requisitions")
                        .with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(request(2)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.employeeId").value(42))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.approvalRequestId").value(9001))
                .andReturn().getResponse().getContentAsString();

        Long id = mapper.readTree(response).get("id").longValue();
        verify(workflow).startApproval(eq("PURCHASE_REQUISITION"), eq(id),
                argThat(amount -> amount != null &&
                        amount.compareTo(new BigDecimal("5000")) == 0),
                eq("TEST-M2"), eq("employee02"));

        // Force SQL writes and clear the first-level cache before reading back.
        entityManager.flush();
        entityManager.clear();
        mockMvc.perform(get("/api/purchasing/requisitions/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.approvalRequestId").value(9001))
                .andExpect(jsonPath("$.itemName").value("Laptop"))
                .andExpect(jsonPath("$.quantity").value(2));
    }

    // UC2.1 - Reject RM12,500 against a budget of RM10,000.
    @Test
    void insufficientBudgetStopsSubmissionBeforeApproval() throws Exception {
        mockMvc.perform(post("/api/purchasing/requisitions")
                        .with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(request(5)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Insufficient budget"));

        verify(workflow, never()).startApproval(any(), any(), any(), any(), any());
        assertEquals(0L, entityManager.createQuery(
                "select count(r) from Requisition r where r.department = :department",
                Long.class).setParameter("department", "TEST-M2").getSingleResult().longValue());
    }
}
