package com.procureflow.workflow.osgi;

import com.procureflow.workflow.WorkflowService;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;

import java.time.LocalDateTime;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Runs the overdue check every hour, as @Scheduled does in Spring Boot (UC5.5). */
@Component(service = EscalationTask.class, immediate = true)
public class EscalationTask {

    private static final Logger log = Logger.getLogger(EscalationTask.class.getName());

    @Reference
    private WorkflowService workflowService;

    private ScheduledExecutorService executor;

    @Activate
    protected void activate() {
        executor = Executors.newSingleThreadScheduledExecutor(task -> {
            Thread thread = new Thread(task, "approval-escalation");
            thread.setDaemon(true);
            return thread;
        });
        executor.scheduleAtFixedRate(this::run, 1, 1, TimeUnit.HOURS);
    }

    @Deactivate
    protected void deactivate() {
        executor.shutdownNow();
    }

    // An uncaught exception would cancel every later run.
    private void run() {
        try {
            workflowService.escalateOverdue(LocalDateTime.now());
        } catch (RuntimeException ex) {
            log.log(Level.WARNING, "The overdue approval check failed", ex);
        }
    }
}
