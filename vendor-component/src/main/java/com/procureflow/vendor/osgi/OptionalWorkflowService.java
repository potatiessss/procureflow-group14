package com.procureflow.vendor.osgi;

import com.procureflow.workflow.ApprovalStatus;
import com.procureflow.workflow.WorkflowService;

import java.math.BigDecimal;
import java.util.function.Supplier;
import java.util.logging.Logger;

/**
 * Wraps an OSGi @Reference(cardinality=OPTIONAL, policy=DYNAMIC) field so
 * VendorServiceImpl can be built once in @Activate and keep working whether
 * the real WorkflowService bundle is started, stopped or never installed -
 * each call re-reads the field through the supplier instead of caching it.
 */
public class OptionalWorkflowService implements WorkflowService {

    private static final Logger log = Logger.getLogger(OptionalWorkflowService.class.getName());

    private final Supplier<WorkflowService> reference;

    public OptionalWorkflowService(Supplier<WorkflowService> reference) {
        this.reference = reference;
    }

    @Override
    public Long startApproval(String requestType, Long referenceId, BigDecimal amount, String department, String requestedBy) {
        WorkflowService service = reference.get();
        if (service == null) {
            log.warning("WorkflowService not available - skipping startApproval for " + requestType + " " + referenceId);
            return null;
        }
        return service.startApproval(requestType, referenceId, amount, department, requestedBy);
    }

    @Override
    public ApprovalStatus getStatus(Long approvalRequestId) {
        WorkflowService service = reference.get();
        if (service == null) {
            log.warning("WorkflowService not available - skipping getStatus for " + approvalRequestId);
            return null;
        }
        return service.getStatus(approvalRequestId);
    }

    @Override
    public void approve(Long approvalRequestId, String approver, String comment) {
        WorkflowService service = reference.get();
        if (service == null) {
            log.warning("WorkflowService not available - skipping approve for " + approvalRequestId);
            return;
        }
        service.approve(approvalRequestId, approver, comment);
    }

    @Override
    public void reject(Long approvalRequestId, String approver, String comment) {
        WorkflowService service = reference.get();
        if (service == null) {
            log.warning("WorkflowService not available - skipping reject for " + approvalRequestId);
            return;
        }
        service.reject(approvalRequestId, approver, comment);
    }
}
