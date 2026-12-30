package com.procureflow.workflow.osgi;

import com.procureflow.workflow.ApprovalStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

@DisplayName("WorkflowServiceComponent (OSGi) Tests")
class WorkflowServiceComponentTest {

    private WorkflowServiceComponent component;

    @BeforeEach
    void activate() {
        component = new WorkflowServiceComponent();
        component.activate();
    }

    @Test
    @DisplayName("TC5.3-06 The component works while Module 4 is not installed")
    void worksWithoutNotificationService() {
        Long id = component.startApproval("PURCHASE_REQUISITION", 1L, new BigDecimal("6000"), "IT", "officer1");
        component.approve(id, "manager1", null);
        component.approve(id, "admin1", null);
        assertEquals(ApprovalStatus.APPROVED, component.getStatus(id));

        Long overdue = component.startApproval("PURCHASE_REQUISITION", 2L, BigDecimal.TEN, "IT", "officer1");
        assertEquals(List.of(overdue),
                component.escalateOverdue(LocalDateTime.now().plusHours(49)).escalatedRequestIds());
    }

    @Test
    @DisplayName("TC5.3-07 A vendor saved before this bundle started can still be approved")
    void acceptsRecordWithoutApprovalRequest() {
        assertDoesNotThrow(() -> component.approve(null, "gogo-demo", "Vendor onboarding approved"));
    }
}
