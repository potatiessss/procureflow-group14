package com.procureflow.notification;

// Time spent in one process stage, in hours, across the requests in a period.
public record StageCycleTime(
        String stageName,
        int requestCount,
        double averageHours,
        double minHours,
        double maxHours
) {
}
