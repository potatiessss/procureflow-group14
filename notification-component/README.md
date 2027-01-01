# notification-component

**Owner:** Tiew Yi Xu
**Module:** 4 - Notification, Audit & Process Analytics
**Status:** Built, modified from the base app's approval history

## Use cases

- UC4.1 Rule-based alerts at each stage
- UC4.2 Pending task reminders
- UC4.3 Record audit trail
- UC4.4 View audit trail of a request
- UC4.5 Cycle-time and bottleneck dashboard
- UC4.6 Scheduled monthly report export

Other modules call this module only through `NotificationService` (`sendAlert`, `recordAudit`, `getAuditTrail`, `sendReminder`).

## Spring Boot endpoints

All under `/api/notifications`.

| Method | Path | Use case | Role |
|---|---|---|---|
| GET | `/` | My notifications (UC4.1) | any logged-in user |
| POST | `/{alertId}/read` | Mark an alert as read (UC4.1) | any logged-in user |
| POST | `/rules` | Add or change an alert rule (UC4.1) | ADMIN |
| GET | `/audit/{entityType}/{entityId}` | Audit trail of one request (UC4.4) | any logged-in user, employees see only their own |
| GET | `/dashboard` | Cycle-time dashboard (UC4.5) | MANAGER, ADMIN |
| POST | `/reports/{month}` | Export a monthly report as PDF (UC4.6) | ADMIN |
| GET | `/reports` | List saved reports (UC4.6) | MANAGER, ADMIN |
| GET | `/reports/{month}` | Download a saved report (UC4.6) | MANAGER, ADMIN |

`MonthlyReportScheduler` exports the previous month at 12:30 a.m. on the first day of every month.

## Gogo commands

Scope `notification`: `alert`, `rule`, `list`, `read`, `remind`, `record`, `audit`, `dashboard`, `report`.

The OSGi version keeps its data in memory and has no PDF library, so `notification:report` prints the report in the shell.
