package com.procureflow.notification.impl;

import com.procureflow.notification.AuditEntry;
import com.procureflow.notification.CycleTimeReport;
import com.procureflow.notification.CycleTimeReport.LongestWaitingRequest;
import com.procureflow.notification.StageCycleTime;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.DoubleSummaryStatistics;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Calculate Stage Cycle Times. 
 * A stage is the step between two audit entries of the same request, for example "VENDOR: REGISTERED to APPROVED",
 * and its cycle time is the difference between the two entry times.
 */
class CycleTimeCalculator {

    private static final int MAX_LONGEST_WAITING_REQUESTS = 5;
    private static final double MILLIS_PER_HOUR = 3_600_000.0;
    private static final int NOT_FINISHED = -1;

    /**
     * The actions that finish a request. 
     * Anything after the first one, such as suspending an approved vendor, 
     * is not processing time and is left out. 
     * A request type that is not listed here always counts as in progress.
     */
    private static final Map<String, Set<String>> FINAL_ACTIONS_BY_REQUEST_TYPE = Map.of(
            "VENDOR", Set.of("APPROVED", "REJECTED", "SUSPENDED", "BLACKLISTED", "REACTIVATED"),
            "REQUISITION", Set.of("ORDERED", "REJECTED", "CANCELLED"),
            "PURCHASE_ORDER", Set.of("PURCHASE_ORDER_CREATED", "CLOSED", "CANCELLED"),
            "INVOICE", Set.of("PAID", "REJECTED", "PAYMENT_RECORDED", "MISMATCH_REJECTED"),
            "PAYMENT", Set.of("PAID", "CANCELLED"),
            "APPROVAL_REQUEST", Set.of("APPROVED", "REJECTED"));

    // One stage that one request has gone through.
    private record CompletedStage(String stageName, String entityType, Long entityId, double durationHours) {
    }

    private final AuditRepository auditRepository;
    private final BottleneckDetector bottleneckDetector;

    CycleTimeCalculator(AuditRepository auditRepository, BottleneckDetector bottleneckDetector) {
        this.auditRepository = auditRepository;
        this.bottleneckDetector = bottleneckDetector;
    }

    // Calculates the report for the dates, for one request type or for all of them if it is null or blank.
    CycleTimeReport calculateStageCycleTimes(LocalDate startDate, LocalDate endDate, String requestType) {
        if (startDate == null || endDate == null) {
            throw new IllegalArgumentException("Start date and end date are required");
        }
        if (endDate.isBefore(startDate)) {
            throw new IllegalArgumentException("The end date must be after the start date");
        }

        LocalDateTime periodStart = startDate.atStartOfDay();
        LocalDateTime periodEnd = endDate.plusDays(1).atStartOfDay();
        List<AuditEntry> auditEntries = auditRepository.findAllBefore(periodEnd).stream()
                .filter(entry -> requestType == null || requestType.isBlank()
                        || entry.entityType().equals(requestType))
                .toList();
        boolean noActivity = auditEntries.stream().allMatch(entry -> entry.timestamp().isBefore(periodStart));

        List<CompletedStage> completedStages = new ArrayList<>();
        List<Double> endToEndHours = new ArrayList<>();
        int requestsCompleted = 0;
        int requestsInProgress = 0;

        for (List<AuditEntry> requestEntries : groupByRequest(auditEntries)) {
            int finalActionIndex = findFinalActionIndex(requestEntries);
            boolean finished = finalActionIndex != NOT_FINISHED;
            int lastStageIndex = finished ? finalActionIndex : requestEntries.size() - 1;

            for (int entryIndex = 1; entryIndex <= lastStageIndex; entryIndex++) {
                AuditEntry stageEnd = requestEntries.get(entryIndex);
                // A stage belongs to the period in which it was finished.
                if (!stageEnd.timestamp().isBefore(periodStart)) {
                    completedStages.add(toCompletedStage(requestEntries.get(entryIndex - 1), stageEnd));
                }
            }

            if (!finished) {
                requestsInProgress++;
            } else if (!requestEntries.get(finalActionIndex).timestamp().isBefore(periodStart)) {
                requestsCompleted++;
                // With only the final entry there is no starting time to measure from.
                if (finalActionIndex > 0) {
                    endToEndHours.add(hoursBetween(requestEntries.get(0), requestEntries.get(finalActionIndex)));
                }
            }
        }

        List<StageCycleTime> stageCycleTimes = summariseByStage(completedStages);
        String bottleneckStage = bottleneckDetector.findBottleneckStage(stageCycleTimes).orElse(null);
        double averageEndToEndHours = endToEndHours.stream()
                .mapToDouble(Double::doubleValue).average().orElse(0.0);

        return new CycleTimeReport(startDate, endDate, noActivity, stageCycleTimes, bottleneckStage,
                findLongestWaitingRequests(completedStages, bottleneckStage),
                averageEndToEndHours, requestsCompleted, requestsInProgress);
    }

    // Puts the entries of the same request together, for example all entries of VENDOR 1.
    private Collection<List<AuditEntry>> groupByRequest(List<AuditEntry> auditEntries) {
        return auditEntries.stream()
                .filter(entry -> !isApprovalSetting(entry))
                .collect(Collectors.groupingBy(entry -> entry.entityType() + "#" + entry.entityId(),
                        LinkedHashMap::new, Collectors.toList()))
                .values();
    }

    // Module 5 also records its approval rules and delegations. They are settings, not requests.
    private boolean isApprovalSetting(AuditEntry entry) {
        return entry.entityType().equals("APPROVAL_RULE") || entry.entityType().equals("DELEGATION");
    }

    // Finds the position of the action that finished the request, or NOT_FINISHED.
    private int findFinalActionIndex(List<AuditEntry> requestEntries) {
        String requestType = requestEntries.get(0).entityType();
        Set<String> finalActions = FINAL_ACTIONS_BY_REQUEST_TYPE.getOrDefault(requestType, Set.of());
        for (int entryIndex = 0; entryIndex < requestEntries.size(); entryIndex++) {
            if (finalActions.contains(requestEntries.get(entryIndex).action())) {
                return entryIndex;
            }
        }
        return NOT_FINISHED;
    }

    // Turns two entries that follow each other into one stage with its duration.
    private CompletedStage toCompletedStage(AuditEntry stageStart, AuditEntry stageEnd) {
        String stageName = stageStart.entityType() + ": " + stageStart.action() + " to " + stageEnd.action();
        return new CompletedStage(stageName, stageStart.entityType(), stageStart.entityId(),
                hoursBetween(stageStart, stageEnd));
    }

    // The time between two entries in hours, for example 1.5.
    private double hoursBetween(AuditEntry earlierEntry, AuditEntry laterEntry) {
        return Duration.between(earlierEntry.timestamp(), laterEntry.timestamp()).toMillis() / MILLIS_PER_HOUR;
    }

    // Works out the count and the average, shortest and longest time of each stage.
    private List<StageCycleTime> summariseByStage(List<CompletedStage> completedStages) {
        Map<String, DoubleSummaryStatistics> hoursByStageName = completedStages.stream()
                .collect(Collectors.groupingBy(CompletedStage::stageName, LinkedHashMap::new,
                        Collectors.summarizingDouble(CompletedStage::durationHours)));

        List<StageCycleTime> stageCycleTimes = new ArrayList<>();
        hoursByStageName.forEach((stageName, hours) -> stageCycleTimes.add(new StageCycleTime(
                stageName, (int) hours.getCount(), hours.getAverage(), hours.getMin(), hours.getMax())));
        return stageCycleTimes;
    }

    // Lists the requests that waited longest in the bottleneck stage, at most five.
    private List<LongestWaitingRequest> findLongestWaitingRequests(List<CompletedStage> completedStages,
                                                                   String bottleneckStage) {
        return completedStages.stream()
                .filter(stage -> stage.stageName().equals(bottleneckStage))
                .sorted(Comparator.comparingDouble(CompletedStage::durationHours).reversed())
                .limit(MAX_LONGEST_WAITING_REQUESTS)
                .map(stage -> new LongestWaitingRequest(
                        stage.entityType(), stage.entityId(), stage.durationHours()))
                .toList();
    }
}
