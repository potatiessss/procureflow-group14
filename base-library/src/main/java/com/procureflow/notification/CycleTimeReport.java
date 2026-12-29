package com.procureflow.notification;

import java.time.LocalDate;
import java.util.List;

/**
 * Result of the cycle-time and bottleneck dashboard. 
 * The end-to-end average covers completed requests only; 
 * {@code bottleneckStage} is null when no stage was finished in the period.
 */
public record CycleTimeReport(
        LocalDate startDate,
        LocalDate endDate,
        boolean noActivity,
        List<StageCycleTime> stages,
        String bottleneckStage,
        List<LongestWaitingRequest> longestWaitingRequests,
        double averageEndToEndHours,
        int requestsCompleted,
        int requestsInProgress
) {

    // One of the requests that waited longest in the bottleneck stage.
    public record LongestWaitingRequest(
            String entityType,
            Long entityId,
            double waitingHours
    ) {
    }
}
