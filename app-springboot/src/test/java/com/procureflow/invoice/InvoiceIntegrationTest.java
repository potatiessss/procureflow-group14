package com.procureflow.invoice;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.procureflow.notification.AuditEntry;
import com.procureflow.notification.NotificationService;
import com.procureflow.notification.UserNotification;
import com.procureflow.vendor.DocumentType;
import com.procureflow.vendor.VendorDocument;
import com.procureflow.vendor.VendorRequest;
import com.procureflow.vendor.VendorResponse;
import com.procureflow.vendor.VendorService;
import com.workflow.WorkflowApprovalApplication;
import com.workflow.entity.User;
import com.workflow.enums.Role;
import com.workflow.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = WorkflowApprovalApplication.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("Invoice Integration Tests")
class InvoiceIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private VendorService vendorService;
    @Autowired private NotificationService notificationService;
    @Autowired private UserRepository userRepository;

    private Long createApprovedVendor(String regNo) {
        List<VendorDocument> docs = List.of(
                VendorDocument.builder()
                        .type(DocumentType.BUSINESS_REGISTRATION)
                        .fileName("reg.pdf")
                        .contentType("application/pdf")
                        .sizeBytes(1024)
                        .build(),
                VendorDocument.builder()
                        .type(DocumentType.BANK_DETAILS)
                        .fileName("bank.pdf")
                        .contentType("application/pdf")
                        .sizeBytes(1024)
                        .build());
        VendorResponse vendor = vendorService.registerVendor(
                new VendorRequest("Invoice Test Vendor", regNo, "vendor@example.com", "0123456789", "123 Main St"),
                docs,
                "officer1");
        return vendorService.approveVendor(vendor.id(), "manager1").id();
    }

    @Test
    @WithMockUser(roles = {"EMPLOYEE", "MANAGER", "ADMIN"})
    @DisplayName("Should capture, 3-way match, schedule payment, and record payment end to end")
    void shouldCaptureMatchScheduleAndRecordPayment() throws Exception {
        Long vendorId = createApprovedVendor("INV-REG-100");

        InvoiceCaptureRequest captureRequest = new InvoiceCaptureRequest(
                "INV-IT-001",
                vendorId,
                501L,
                4,
                new BigDecimal("50.00"),
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 31));

        String captureResponse = mockMvc.perform(post("/api/invoices")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(captureRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CAPTURED"))
                .andExpect(jsonPath("$.totalAmount").value(200.00))
                .andReturn().getResponse().getContentAsString();

        Long invoiceId = objectMapper.readTree(captureResponse).get("id").asLong();

        ThreeWayMatchRequest matchRequest = new ThreeWayMatchRequest(701L, 4, new BigDecimal("50.00"), 4);
        mockMvc.perform(post("/api/invoices/" + invoiceId + "/match")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(matchRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("MATCHED"))
                .andExpect(jsonPath("$.matchStatus").value("MATCHED"));

        SchedulePaymentRequest scheduleRequest = new SchedulePaymentRequest(
                LocalDate.of(2026, 12, 28), "BANK_TRANSFER");
        String scheduleResponse = mockMvc.perform(post("/api/invoices/" + invoiceId + "/schedule-payment")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(scheduleRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("SCHEDULED"))
                .andReturn().getResponse().getContentAsString();

        Long paymentId = objectMapper.readTree(scheduleResponse).get("id").asLong();

        mockMvc.perform(post("/api/invoices/payments/" + paymentId + "/record")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RecordPaymentRequest("TXN-IT-001"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAID"))
                .andExpect(jsonPath("$.paymentReference").value("TXN-IT-001"));

        mockMvc.perform(get("/api/invoices/" + invoiceId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAID"));

        List<AuditEntry> trail = notificationService.getAuditTrail("INVOICE", invoiceId);
        assertEquals(1, trail.size());
        assertEquals("PAYMENT_RECORDED", trail.get(0).action());
    }

    @Test
    @WithMockUser(roles = {"EMPLOYEE", "MANAGER"})
    @DisplayName("Should flag mismatch and allow manager override resolution")
    void shouldFlagAndResolveMismatch() throws Exception {
        Long vendorId = createApprovedVendor("INV-REG-200");
        if (!userRepository.existsByUsername("inv.manager")) {
            userRepository.save(User.builder()
                    .username("inv.manager")
                    .email("inv.manager@example.com")
                    .password("not-used")
                    .fullName("inv.manager")
                    .role(Role.MANAGER)
                    .build());
        }

        InvoiceCaptureRequest captureRequest = new InvoiceCaptureRequest(
                "INV-IT-002",
                vendorId,
                502L,
                5,
                new BigDecimal("30.00"),
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 31));

        String captureResponse = mockMvc.perform(post("/api/invoices")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(captureRequest)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        Long invoiceId = objectMapper.readTree(captureResponse).get("id").asLong();

        ThreeWayMatchRequest mismatchRequest = new ThreeWayMatchRequest(702L, 5, new BigDecimal("25.00"), 5);
        mockMvc.perform(post("/api/invoices/" + invoiceId + "/match")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(mismatchRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("MISMATCH_FLAGGED"))
                .andExpect(jsonPath("$.matchStatus").value("MISMATCH_PRICE"));

        List<UserNotification> alerts = notificationService.getNotifications("inv.manager");
        assertEquals(true, alerts.stream().anyMatch(
                alert -> "INVOICE_MISMATCH".equals(alert.eventType())
                        && alert.message().contains("INV-IT-002")));

        mockMvc.perform(post("/api/invoices/" + invoiceId + "/resolve-mismatch")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new MismatchResolutionRequest(true, "Approved unit price update"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("MATCHED"))
                .andExpect(jsonPath("$.matchStatus").value("RESOLVED"));

        List<AuditEntry> trail = notificationService.getAuditTrail("INVOICE", invoiceId);
        assertEquals(1, trail.size());
        assertEquals("MISMATCH_RESOLVED", trail.get(0).action());
    }

    @Test
    @WithMockUser(roles = {"EMPLOYEE"})
    @DisplayName("Should forbid EMPLOYEE from scheduling payment")
    void shouldForbidEmployeeSchedulingPayment() throws Exception {
        mockMvc.perform(post("/api/invoices/1/schedule-payment")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new SchedulePaymentRequest(LocalDate.of(2026, 12, 28), "BANK_TRANSFER"))))
                .andExpect(status().isForbidden());
    }
}
