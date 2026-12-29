package com.procureflow.notification.controller;

import com.procureflow.notification.CycleTimeReport;
import com.procureflow.notification.NotificationService;
import com.procureflow.notification.UserNotification;
import com.procureflow.notification.dto.AlertRuleRequest;
import com.procureflow.notification.dto.AuditTrailResponse;
import com.procureflow.notification.dto.MonthlyReportSummary;
import com.procureflow.notification.service.AuditTrailViewService;
import com.procureflow.notification.service.MonthlyReportArchiveService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

// Receives the HTTP requests of Module 4 and passes each one to a service.
@RestController
@RequestMapping("/api/notifications")
@Tag(name = "Notifications", description = "Module 4 - Notification, Audit & Process Analytics")
@SecurityRequirement(name = "bearerAuth")
public class NotificationController {

    private static final int DEFAULT_DASHBOARD_DAYS = 30;

    private final NotificationService notificationService;
    private final AuditTrailViewService auditTrailViewService;
    private final MonthlyReportArchiveService monthlyReportArchiveService;

    public NotificationController(NotificationService notificationService,
                                  AuditTrailViewService auditTrailViewService,
                                  MonthlyReportArchiveService monthlyReportArchiveService) {
        this.notificationService = notificationService;
        this.auditTrailViewService = auditTrailViewService;
        this.monthlyReportArchiveService = monthlyReportArchiveService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'MANAGER', 'ADMIN')")
    @Operation(summary = "List my notifications, newest first, with my own read status (UC4.1)")
    public List<UserNotification> getMyNotifications(Authentication authentication) {
        return notificationService.getNotifications(authentication.getName());
    }

    @PostMapping("/{alertId}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'MANAGER', 'ADMIN')")
    @Operation(summary = "Mark one of my notifications as read, for me only (UC4.1)")
    public void markAsRead(@PathVariable Long alertId, Authentication authentication) {
        notificationService.markAsRead(alertId, authentication.getName());
    }

    @PostMapping("/rules")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Create or update the alert rule for an event type and role, or switch it on or off (UC4.1)")
    public void saveAlertRule(@RequestBody AlertRuleRequest request) {
        boolean active = request.active() == null || request.active();
        notificationService.saveAlertRule(
                request.eventType(), request.recipientRole(), request.messageTemplate(), active);
    }

    @GetMapping("/audit/{entityType}/{entityId}")
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'MANAGER', 'ADMIN')")
    @Operation(summary = "Audit trail of one request, oldest first; employees only see requests they created (UC4.4)")
    public AuditTrailResponse getAuditTrail(
            @PathVariable String entityType,
            @PathVariable Long entityId,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            Authentication authentication) {
        return auditTrailViewService.getAuditTrail(entityType, entityId, action, startDate, endDate,
                authentication.getName(), canViewAnyRequest(authentication));
    }

    @GetMapping("/dashboard")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    @Operation(summary = "Cycle time per stage and the bottleneck, last 30 days by default; "
            + "requestType limits it to one type such as VENDOR (UC4.5)")
    public CycleTimeReport getCycleTimeDashboard(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) String requestType) {
        LocalDate periodEnd = endDate != null ? endDate : LocalDate.now();
        LocalDate periodStart = startDate != null ? startDate : periodEnd.minusDays(DEFAULT_DASHBOARD_DAYS);
        return notificationService.getCycleTimeReport(periodStart, periodEnd, requestType);
    }

    @PostMapping("/reports/{month}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Export the process report of a finished month, e.g. 2026-11, and download the PDF (UC4.6)")
    public ResponseEntity<byte[]> exportMonthlyReport(@PathVariable YearMonth month) {
        return toPdfDownload(month, notificationService.exportMonthlyReport(month).pdf());
    }

    @GetMapping("/reports")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    @Operation(summary = "List the saved monthly reports (UC4.6)")
    public List<MonthlyReportSummary> listMonthlyReports() {
        return monthlyReportArchiveService.listSavedReports();
    }

    @GetMapping("/reports/{month}")
    @PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")
    @Operation(summary = "Download a saved monthly report (UC4.6)")
    public ResponseEntity<byte[]> downloadMonthlyReport(@PathVariable YearMonth month) {
        return toPdfDownload(month, monthlyReportArchiveService.getSavedReportPdf(month));
    }

    // Managers and admins may view every request; employees only their own.
    private boolean canViewAnyRequest(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_MANAGER")
                        || authority.getAuthority().equals("ROLE_ADMIN"));
    }

    // Sends the PDF to the browser as a file to download.
    private ResponseEntity<byte[]> toPdfDownload(YearMonth month, byte[] pdf) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename("monthly-process-report-" + month + ".pdf").build().toString())
                .body(pdf);
    }
}
