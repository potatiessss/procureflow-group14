package com.procureflow.notification;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import com.procureflow.notification.impl.NotificationServiceImpl;
import com.procureflow.notification.scheduler.MonthlyReportScheduler;
import com.procureflow.vendor.DocumentType;
import com.procureflow.vendor.VendorDocument;
import com.procureflow.vendor.VendorRequest;
import com.procureflow.vendor.VendorService;
import com.workflow.WorkflowApprovalApplication;
import com.workflow.entity.User;
import com.workflow.enums.Role;
import com.workflow.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;

import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Exercises the full controller -> service -> JPA repository chain for Module 4,
 * using real vendor actions as the source of the alerts and audit entries.
 */
@SpringBootTest(classes = WorkflowApprovalApplication.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("Notification Integration Tests")
class NotificationIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private VendorService vendorService;
    @Autowired private NotificationService notificationService;
    @Autowired private MonthlyReportScheduler monthlyReportScheduler;

    @BeforeEach
    void createUsers() {
        createUser("n.officer1", Role.EMPLOYEE);
        createUser("n.officer2", Role.EMPLOYEE);
        createUser("n.manager", Role.MANAGER);
        createUser("n.admin", Role.ADMIN);
    }

    private void createUser(String username, Role role) {
        if (!userRepository.existsByUsername(username)) {
            userRepository.save(User.builder()
                    .username(username)
                    .email(username + "@example.com")
                    .password("not-used")
                    .fullName(username)
                    .role(role)
                    .build());
        }
    }

    private RequestPostProcessor officer1() {
        return user("n.officer1").roles("EMPLOYEE");
    }

    private RequestPostProcessor officer2() {
        return user("n.officer2").roles("EMPLOYEE");
    }

    private RequestPostProcessor manager() {
        return user("n.manager").roles("MANAGER");
    }

    private RequestPostProcessor admin() {
        return user("n.admin").roles("ADMIN");
    }

    private Long registerVendor(String name, String regNo) {
        List<VendorDocument> documents = List.of(
                document(DocumentType.BUSINESS_REGISTRATION),
                document(DocumentType.BANK_DETAILS));
        return vendorService.registerVendor(
                new VendorRequest(name, regNo, "vendor@example.com", "0123456789", "123 Main St"),
                documents, "n.officer1").id();
    }

    private VendorDocument document(DocumentType type) {
        return VendorDocument.builder()
                .type(type).fileName("file.pdf").contentType("application/pdf").sizeBytes(1024).build();
    }

    private JsonNode findNotification(RequestPostProcessor user, String message) throws Exception {
        String response = mockMvc.perform(get("/api/notifications").with(user))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        for (JsonNode notification : objectMapper.readTree(response)) {
            if (notification.get("message").asText().equals(message)) {
                return notification;
            }
        }
        throw new AssertionError("Notification not found: " + message);
    }

    @Test
    @DisplayName("The real NotificationService replaces the vendor module's fallback")
    void realServiceIsInjected() {
        assertInstanceOf(NotificationServiceImpl.class, notificationService);
    }

    @Test
    @DisplayName("Approving a vendor alerts every officer, and reading it affects one officer only")
    void vendorApprovalAlertsOfficersWithReadStatusPerUser() throws Exception {
        Long vendorId = registerVendor("Alert Vendor", "NOTIF-100");
        vendorService.approveVendor(vendorId, "n.manager");

        String message = "Vendor Alert Vendor was approved";
        JsonNode alert = findNotification(officer1(), message);
        assertEquals("UNREAD", alert.get("status").asText());

        mockMvc.perform(post("/api/notifications/" + alert.get("alertId").asLong() + "/read").with(officer1()))
                .andExpect(status().isNoContent());

        assertEquals("READ", findNotification(officer1(), message).get("status").asText());
        assertEquals("UNREAD", findNotification(officer2(), message).get("status").asText());

        mockMvc.perform(post("/api/notifications/" + alert.get("alertId").asLong() + "/read").with(manager()))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("An alert rule set by the admin also alerts the manager when a vendor is suspended")
    void alertRuleAddsManagerToSuspensionAlert() throws Exception {
        mockMvc.perform(post("/api/notifications/rules").with(admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"eventType\": \"VENDOR_SUSPENDED\", \"recipientRole\": \"MANAGER\", "
                                + "\"messageTemplate\": \"{message}. Check its open purchase orders.\"}"))
                .andExpect(status().isNoContent());

        Long vendorId = registerVendor("Rule Vendor", "NOTIF-200");
        vendorService.approveVendor(vendorId, "n.manager");
        // A reason over 255 characters checks that long alerts and audit details can be stored.
        String reason = "Late deliveries " + "x".repeat(300);
        vendorService.suspendVendor(vendorId, "n.admin", reason, LocalDate.now().plusDays(5));

        mockMvc.perform(get("/api/notifications").with(manager()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].message",
                        hasItem(endsWith(reason + ". Check its open purchase orders."))));
    }

    @Test
    @DisplayName("Only an admin can change alert rules, and a wrong role is refused")
    void alertRulesAreAdminOnlyAndValidated() throws Exception {
        String body = "{\"eventType\": \"VENDOR_APPROVED\", \"recipientRole\": \"GUEST\", \"messageTemplate\": \"x\"}";

        mockMvc.perform(post("/api/notifications/rules").with(manager())
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/notifications/rules").with(admin())
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("A reminder is saved once a day and only its approver sees it")
    void reminderReachesOnlyTheApproverOncePerDay() throws Exception {
        List<PendingTask> tasks = List.of(
                new PendingTask(9001L, "VENDOR_ONBOARDING", 42L, LocalDateTime.now().minusHours(30)));

        notificationService.sendReminder("n.manager", tasks);
        notificationService.sendReminder("n.manager", tasks);

        assertEquals(1, notificationService.getNotifications("n.manager").stream()
                .filter(notification -> notification.alertType() == AlertType.REMINDER).count());
        // A user without a role in the database must not see reminders sent to others.
        assertTrue(notificationService.getNotifications("not.registered").isEmpty());
    }

    @Test
    @DisplayName("Audit trail is in time order, can be filtered, and officers only see their own requests")
    void auditTrailIsOrderedFilteredAndProtected() throws Exception {
        Long vendorId = registerVendor("Audit Vendor", "NOTIF-300");
        vendorService.approveVendor(vendorId, "n.manager");
        String url = "/api/notifications/audit/VENDOR/" + vendorId;

        mockMvc.perform(get(url).with(manager()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.steps.length()").value(2))
                .andExpect(jsonPath("$.steps[0].action").value("REGISTERED"))
                .andExpect(jsonPath("$.steps[0].actor").value("n.officer1"))
                .andExpect(jsonPath("$.steps[1].action").value("APPROVED"))
                .andExpect(jsonPath("$.steps[1].minutesSincePreviousStep").value(0));

        mockMvc.perform(get(url).param("action", "APPROVED").with(manager()))
                .andExpect(jsonPath("$.steps.length()").value(1));
        mockMvc.perform(get(url).param("startDate", LocalDate.now().plusDays(1).toString()).with(manager()))
                .andExpect(jsonPath("$.steps.length()").value(0));

        mockMvc.perform(get(url).with(officer1())).andExpect(status().isOk());
        mockMvc.perform(get(url).with(officer2())).andExpect(status().isForbidden());

        mockMvc.perform(get("/api/notifications/audit/VENDOR/999999").with(officer1()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("No history was found for this request"));
    }

    @Test
    @DisplayName("Managers see the dashboard, employees are refused, and wrong dates are rejected")
    void dashboardShowsStagesAndChecksAccessAndDates() throws Exception {
        Long vendorId = registerVendor("Dashboard Vendor", "NOTIF-400");
        vendorService.approveVendor(vendorId, "n.manager");

        mockMvc.perform(get("/api/notifications/dashboard").with(manager()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.startDate").value(LocalDate.now().minusDays(30).toString()))
                .andExpect(jsonPath("$.noActivity").value(false))
                .andExpect(jsonPath("$.stages[*].stageName", hasItem("VENDOR: REGISTERED to APPROVED")))
                .andExpect(jsonPath("$.bottleneckStage").isNotEmpty());

        mockMvc.perform(get("/api/notifications/dashboard").param("requestType", "PAYMENT").with(manager()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.noActivity").value(true));

        mockMvc.perform(get("/api/notifications/dashboard").with(officer1()))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/notifications/dashboard")
                        .param("startDate", "2026-12-31").param("endDate", "2026-12-01").with(manager()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("The end date must be after the start date"));
    }

    @Test
    @DisplayName("Admin exports a finished month as a PDF that is then listed and downloadable")
    void adminExportsMonthlyReport() throws Exception {
        YearMonth month = YearMonth.now().minusMonths(2);
        String url = "/api/notifications/reports/" + month;

        byte[] exported = mockMvc.perform(post(url).with(admin()))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andReturn().getResponse().getContentAsByteArray();
        String pdfText = new PdfTextExtractor(new PdfReader(exported)).getTextFromPage(1);
        assertTrue(pdfText.contains("Month: " + month), pdfText);
        assertTrue(pdfText.contains("There was no request activity in this month."), pdfText);
        assertTrue(pdfText.contains("Reminders sent: 0"), pdfText);

        // Exporting again replaces the saved report instead of failing or adding a second one.
        mockMvc.perform(post(url).with(admin())).andExpect(status().isOk());

        mockMvc.perform(get("/api/notifications/reports").with(manager()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.month == '" + month + "')]").value(hasSize(1)));
        mockMvc.perform(get(url).with(manager()))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF));

        mockMvc.perform(post(url).with(manager())).andExpect(status().isForbidden());
        mockMvc.perform(post("/api/notifications/reports/" + YearMonth.now()).with(admin()))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/notifications/reports/2000-01").with(admin()))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("The monthly job exports last month and alerts managers and admins")
    void scheduledJobExportsAndAlerts() throws Exception {
        monthlyReportScheduler.exportPreviousMonth();

        String message = "The process report for " + YearMonth.now().minusMonths(1) + " is ready";
        assertEquals("REPORT_READY", findNotification(manager(), message).get("alertType").asText());
        assertEquals("REPORT_READY", findNotification(admin(), message).get("alertType").asText());
    }

    @Test
    @DisplayName("An unauthenticated request is rejected")
    void unauthenticatedRequestIsRejected() throws Exception {
        mockMvc.perform(get("/api/notifications")).andExpect(status().isForbidden());
    }
}
