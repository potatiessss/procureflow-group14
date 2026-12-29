package com.procureflow.workflow;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.procureflow.vendor.DocumentType;
import com.procureflow.vendor.VendorDocument;
import com.procureflow.vendor.VendorRequest;
import com.procureflow.vendor.VendorService;
import com.procureflow.workflow.impl.WorkflowServiceImpl;
import com.procureflow.workflow.repository.ApprovalRequestJpaRepository;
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
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Exercises controller -> service -> JPA for Module 5, together with the real Modules 1 and 4. */
@SpringBootTest(classes = WorkflowApprovalApplication.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("Approval Integration Tests")
class ApprovalIntegrationTest {

    private static final String URL = "/api/approvals";

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private VendorService vendorService;
    @Autowired private WorkflowService workflowService;
    @Autowired private ApprovalRequestJpaRepository requestJpaRepository;

    private final RequestPostProcessor officer = user("w.officer").roles("EMPLOYEE");
    private final RequestPostProcessor otherOfficer = user("w.officer2").roles("EMPLOYEE");
    private final RequestPostProcessor manager = user("w.manager").roles("MANAGER");
    private final RequestPostProcessor admin = user("w.admin").roles("ADMIN");

    @BeforeEach
    void createUsers() {
        createUser("w.officer", Role.EMPLOYEE);
        createUser("w.officer2", Role.EMPLOYEE);
        createUser("w.manager", Role.MANAGER);
        createUser("w.admin", Role.ADMIN);
    }

    private void createUser(String username, Role role) {
        if (!userRepository.existsByUsername(username)) {
            userRepository.save(User.builder().username(username).email(username + "@example.com")
                    .password("not-used").fullName(username).role(role).build());
        }
    }

    private ResultActions send(RequestPostProcessor user, String path, String json) throws Exception {
        return mockMvc.perform(post(URL + path).with(user).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private Long submit(long requisitionId, String amount, String department) throws Exception {
        String response = send(officer, "", "{\"requisitionId\": " + requisitionId + ", \"amount\": " + amount
                + ", \"department\": \"" + department + "\"}")
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("approvalRequestId").asLong();
    }

    @Test
    @DisplayName("TC5.1-06 Only an administrator can save rules, and an overlapping rule is refused")
    void adminConfiguresRules() throws Exception {
        String rule = "{\"requestType\": \"PURCHASE_REQUISITION\", \"department\": \"HR\", \"minAmount\": 0, \"maxAmount\": 1000, "
                + "\"levels\": [{\"approver\": \"ADMIN\", \"timeLimitHours\": 48, \"escalationContact\": \"ADMIN\"}]}";

        send(manager, "/rules", rule).andExpect(status().isForbidden());
        String saved = send(admin, "/rules", rule).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        send(admin, "/rules", rule).andExpect(status().isConflict());

        Long id = submit(1001, "500", "HR");
        mockMvc.perform(get(URL + "/" + id).with(officer)).andExpect(jsonPath("$.assignedTo").value("ADMIN"));

        long ruleId = objectMapper.readTree(saved).get("id").asLong();
        mockMvc.perform(put(URL + "/rules/" + ruleId).with(admin).contentType(MediaType.APPLICATION_JSON)
                        .content(rule.replace("\"minAmount\"", "\"active\": false, \"minAmount\"")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));
        Long next = submit(1002, "500", "HR");
        mockMvc.perform(get(URL + "/" + next).with(officer)).andExpect(jsonPath("$.assignedTo").value("MANAGER"));
    }

    @Test
    @DisplayName("TC5.2-07 A large requisition is approved by a manager and then an administrator, with its history saved")
    void largeRequisitionNeedsBothLevels() throws Exception {
        Long id = submit(1010, "8000", "IT");
        mockMvc.perform(get(URL + "/pending").with(manager)).andExpect(jsonPath("$[*].approvalRequestId", hasItem(id.intValue())));
        mockMvc.perform(get(URL + "/pending").with(admin)).andExpect(jsonPath("$[*].approvalRequestId", not(hasItem(id.intValue()))));

        send(manager, "/" + id + "/approve", "{\"comment\": \"Needed for the lab\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.currentLevel").value(2));
        send(admin, "/" + id + "/approve", "{}")
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.history[*].action", hasItem("LEVEL_APPROVED")))
                .andExpect(jsonPath("$.history.length()").value(3));
    }

    @Test
    @DisplayName("TC5.3-08 Wrong approver, missing reason and repeated decisions are refused with the right error")
    void refusesWrongDecisions() throws Exception {
        Long id = submit(1020, "100", "IT");

        send(admin, "/" + id + "/approve", "{}").andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message", containsString("assigned to MANAGER")));
        send(officer, "/" + id + "/approve", "{}").andExpect(status().isForbidden());
        send(manager, "/" + id + "/reject", "{}").andExpect(status().isBadRequest());
        send(manager, "/" + id + "/reject", "{\"comment\": \"Over budget\"}").andExpect(status().isOk());
        send(manager, "/" + id + "/approve", "{}").andExpect(status().isConflict());
        mockMvc.perform(get(URL + "/" + id).with(otherOfficer)).andExpect(status().isForbidden());
        mockMvc.perform(get(URL + "/999999").with(manager)).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("TC5.3-09 Changes are requested and the requisition is resubmitted with the same approval ID")
    void resubmitsAfterChanges() throws Exception {
        Long id = submit(1030, "100", "IT");
        send(manager, "/" + id + "/request-changes", "{\"comment\": \"Attach the quotation\"}")
                .andExpect(jsonPath("$.status").value("CHANGES_REQUESTED"));
        assertEquals(id, submit(1030, "9000", "IT"));
        mockMvc.perform(get(URL + "/" + id).with(officer)).andExpect(jsonPath("$.totalLevels").value(2));
    }

    @Test
    @DisplayName("TC5.3-10 Registering and approving a vendor in Module 1 updates its approval request")
    void vendorOnboardingUsesThisModule() {
        assertInstanceOf(WorkflowServiceImpl.class, workflowService);
        Long vendorId = vendorService.registerVendor(
                new VendorRequest("Approval Vendor", "WF-100", "v@example.com", "0123456789", "1 Main St"),
                List.of(document(DocumentType.BUSINESS_REGISTRATION), document(DocumentType.BANK_DETAILS)), "w.officer").id();
        ApprovalRequest request = requestJpaRepository.findByRequestTypeAndReferenceId("VENDOR_ONBOARDING", vendorId).get(0);
        assertEquals(ApprovalStatus.PENDING, request.getStatus());

        vendorService.approveVendor(vendorId, "w.manager");

        assertEquals(ApprovalStatus.APPROVED, workflowService.getStatus(request.getId()));
    }

    private VendorDocument document(DocumentType type) {
        return VendorDocument.builder().type(type).fileName("f.pdf").contentType("application/pdf").sizeBytes(1024).build();
    }

    @Test
    @DisplayName("TC5.3-11 Two decisions made at the same moment cannot both be saved")
    void refusesSimultaneousDecisions() throws Exception {
        Long id = submit(1040, "100", "IT");
        ApprovalRequest staleCopy = requestJpaRepository.findById(id).orElseThrow();
        send(manager, "/" + id + "/approve", "{}").andExpect(status().isOk());

        staleCopy.setStatus(ApprovalStatus.REJECTED);
        assertThrows(OptimisticLockingFailureException.class, () -> requestJpaRepository.save(staleCopy));
    }

    @Test
    @DisplayName("TC5.4-06 A manager on leave delegates to an administrator, who decides on the manager's behalf")
    void delegateDecides() throws Exception {
        createUser("w.leave", Role.MANAGER);
        createUser("w.cover", Role.ADMIN);
        Long id = submit(1050, "100", "IT");
        String body = "{\"delegateTo\": \"w.cover\", \"startDate\": \"" + LocalDate.now() + "\", \"endDate\": \""
                + LocalDate.now().plusDays(2) + "\", \"reason\": \"Annual leave\"}";
        RequestPostProcessor onLeave = user("w.leave").roles("MANAGER");
        send(onLeave, "/delegations", body).andExpect(status().isCreated());
        send(onLeave, "/delegations", body).andExpect(status().isConflict());

        send(user("w.cover").roles("ADMIN"), "/" + id + "/approve", "{}")
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.history[1].detail", containsString("on behalf of w.leave")));
    }

    @Test
    @DisplayName("TC5.5-06 An overdue requisition is escalated to the administrator and Module 4 reminds the manager")
    void escalatesOverdueRequisition() throws Exception {
        Long id = submit(1060, "100", "IT");
        String url = "/escalations?asOf=" + LocalDateTime.now().plusHours(49).withNano(0);
        send(manager, url, "").andExpect(status().isForbidden());
        send(admin, url, "").andExpect(status().isOk())
                .andExpect(jsonPath("$.escalatedRequestIds", hasItem(id.intValue())))
                .andExpect(jsonPath("$.remindedApprovers", hasItem("w.manager")));

        mockMvc.perform(get("/api/notifications").with(manager))
                .andExpect(jsonPath("$[*].message", hasItem(containsString("PURCHASE_REQUISITION #1060"))));
        send(admin, "/" + id + "/approve", "{}").andExpect(jsonPath("$.status").value("APPROVED"));
    }

    @Test
    @DisplayName("TC5.3-12 An unauthenticated request is rejected")
    void unauthenticatedRequestIsRejected() throws Exception {
        mockMvc.perform(get(URL + "/pending")).andExpect(status().isForbidden());
    }
}
