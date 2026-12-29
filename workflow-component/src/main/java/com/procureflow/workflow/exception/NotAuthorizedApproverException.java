package com.procureflow.workflow.exception;

/** Thrown when a user tries to decide a level that is not assigned or delegated to them. */
public class NotAuthorizedApproverException extends IllegalStateException {

    public NotAuthorizedApproverException(String username, Long approvalRequestId, String reason) {
        super(username + " cannot decide approval request " + approvalRequestId + ": " + reason);
    }
}
