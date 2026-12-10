# notification-component

**Owner:** Tiew Yi Xu
**Module:** 4 - Notification, Audit & Process Analytics
**Status:** Modified from the base app (not yet implemented - placeholder only)

## Use cases

- Rule-based alerts at each stage
- Pending task reminders
- Audit trail per request
- Cycle-time and bottleneck dashboard
- Scheduled monthly report export

## How to build this out

Copy the pattern from `vendor-component`. This module also has a head start in `app-springboot`'s legacy `com.workflow` package - `ApprovalHistory` is already an audit trail for the base app's workflow, so it's a good reference when designing the audit entities here.

1. Agree the `NotificationService` method signatures with the group, then fill them in at `base-library/src/main/java/com/procureflow/notification/NotificationService.java` (currently an empty interface with a TODO).
2. Add the entities/DTOs this module needs to `base-library` (e.g. `AuditEntry`, `Alert`).
3. In this module, add a `NotificationRepository` interface, an `InMemoryNotificationRepository`, a `NotificationServiceImpl` with the real business rules, and JUnit 5 tests.
4. Add an OSGi wrapper under `com.procureflow.notification.osgi` (`@Component(service = NotificationService.class)`).
5. Wire it into `app-springboot` (a `@Configuration` class + a `@RestController`) and into `app-osgi` (add this module as a dependency so its bundle gets picked up by the launcher).

Please announce any changes to `base-library` in the group chat first - other members depend on it too.
