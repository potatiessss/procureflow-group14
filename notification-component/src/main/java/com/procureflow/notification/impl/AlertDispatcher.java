package com.procureflow.notification.impl;

import com.procureflow.notification.Alert;
import com.procureflow.notification.AlertRead;
import com.procureflow.notification.AlertStatus;
import com.procureflow.notification.AlertType;
import com.procureflow.notification.UserNotification;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.function.Function;
import java.util.stream.Collectors;

// Sends stage alerts and shows each user their own notification list.
class AlertDispatcher {

    private final NotificationRepository notificationRepository;
    private final AlertRuleMatcher alertRuleMatcher;
    private final UserRoleLookup userRoleLookup;
    private final Clock clock;

    AlertDispatcher(NotificationRepository notificationRepository, AlertRuleMatcher alertRuleMatcher,
                    UserRoleLookup userRoleLookup, Clock clock) {
        this.notificationRepository = notificationRepository;
        this.alertRuleMatcher = alertRuleMatcher;
        this.userRoleLookup = userRoleLookup;
        this.clock = clock;
    }

    // Checks the input, then saves one alert for each role chosen by the alert rules.
    void sendAlert(String eventType, String recipientRole, String message) {
        NotificationValidator.requireEventType(eventType);
        NotificationValidator.requireRecipientRole(recipientRole);
        NotificationValidator.requireText(message, "Message");

        AlertType alertType = NotificationServiceImpl.REPORT_READY_EVENT.equals(eventType)
                ? AlertType.REPORT_READY
                : AlertType.STAGE_ALERT;
        LocalDateTime sentAt = LocalDateTime.now(clock);

        alertRuleMatcher.matchAlertRules(eventType, recipientRole, message).forEach((role, alertText) ->
                notificationRepository.saveAlert(Alert.builder()
                        .alertType(alertType)
                        .eventType(eventType)
                        .recipientRole(role)
                        .message(alertText)
                        .sentAt(sentAt)
                        .build()));
    }

    // Returns the alerts sent to the user or to the user's role, each marked READ or UNREAD for this user.
    List<UserNotification> getNotifications(String username) {
        NotificationValidator.requireText(username, "Username");

        Map<Long, AlertRead> readsByAlertId = notificationRepository.findReadsByUsername(username).stream()
                .collect(Collectors.toMap(AlertRead::getAlertId, Function.identity()));

        String userRole = userRoleLookup.findRole(username).orElse(null);
        return notificationRepository.findAlertsFor(userRole, username).stream()
                .map(alert -> toUserNotification(alert, readsByAlertId.get(alert.getId())))
                .toList();
    }

    // Saves that this user has read the alert. Does nothing if it was already read.
    void markAsRead(Long alertId, String username) {
        // Looking in the user's own list also stops them from marking someone else's alert.
        UserNotification ownNotification = getNotifications(username).stream()
                .filter(notification -> notification.alertId().equals(alertId))
                .findFirst()
                .orElseThrow(() -> new NoSuchElementException("Notification not found: " + alertId));

        if (ownNotification.status() == AlertStatus.READ) {
            return;
        }
        notificationRepository.saveRead(AlertRead.builder()
                .alertId(alertId)
                .username(username)
                .readAt(LocalDateTime.now(clock))
                .build());
    }

    // Combines an alert with this user's read mark. A null alertRead means the user has not read it.
    private UserNotification toUserNotification(Alert alert, AlertRead alertRead) {
        return new UserNotification(
                alert.getId(),
                alert.getAlertType(),
                alert.getEventType(),
                alert.getMessage(),
                alert.getSentAt(),
                alertRead == null ? AlertStatus.UNREAD : AlertStatus.READ,
                alertRead == null ? null : alertRead.getReadAt());
    }
}
