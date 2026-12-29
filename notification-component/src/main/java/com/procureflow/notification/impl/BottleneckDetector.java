package com.procureflow.notification.impl;

import com.procureflow.notification.StageCycleTime;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

// Finds the stage with the highest average time.
class BottleneckDetector {

    // Returns the name of the slowest stage, or empty if there are no stages.
    Optional<String> findBottleneckStage(List<StageCycleTime> stages) {
        return stages.stream()
                .max(Comparator.comparingDouble(StageCycleTime::averageHours))
                .map(StageCycleTime::stageName);
    }
}
