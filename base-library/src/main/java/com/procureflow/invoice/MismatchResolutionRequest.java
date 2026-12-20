package com.procureflow.invoice;

public record MismatchResolutionRequest(
        boolean approveOverride,
        String resolutionNotes
) {
}
