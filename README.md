# ProcureFlow

ProcureFlow is a procure-to-pay automation platform built for WIF3006 (Component-Based Software Engineering), Universiti Malaya, Semester 1 2026/2027, by Group 14.

The same business logic is implemented **once**, in plain Java, and wrapped two different ways so the group can compare component models in the final report:

1. **Spring Boot** (`app-springboot`) - dependency injection via `@Bean`/`@Autowired`, configuration via `application.yml` + profiles, one classloader, a fat JAR.
2. **OSGi** (`app-osgi`, running on Apache Felix) - dependency injection via Declarative Services (`@Component`/`@Reference`), configuration via bundle manifests, one classloader *per bundle*, services found at runtime through the OSGi service registry.

## What's in this repo

This project started from [DeepsanBhandari/workflow-approval-system](https://github.com/DeepsanBhandari/workflow-approval-system), an approved base app with JWT auth, roles (Employee/Manager/Admin), a multi-level approval workflow and an audit trail. That code now lives inside `app-springboot` under its original package, `com.workflow` (see [Why we kept `com.workflow`](#why-we-kept-comworkflow) below). All credit for that original implementation goes to its author.

On top of that base, five modules were added, one per group member:

| # | Module | Owner | Status |
|---|--------|-------|--------|
| 1 | Vendor Management | Melissa (group leader) | **Built** (new) |
| 2 | Purchase Requisition & Ordering | Saufi Husna | **Built** (new) |
| 3 | Invoice Matching & Payment | Ng Yu Heng | **Built** (new) |
| 4 | Notification, Audit & Process Analytics | Tiew Yi Xu | **Built** (modified from base app) |
| 5 | Workflow & Approval Engine | Aysheh Ahmad | **Built** (modified from base app) |

All five modules are merged into `master` and work together in both the Spring Boot and the OSGi versions.

## Structure

```
procureflow/
├── pom.xml                   parent POM: Java 17, dependency/plugin versions, lists all modules
├── base-library/             shared entities, enums, DTOs and service INTERFACES only - plain Java
├── vendor-component/         Module 1: Vendor Management
├── purchasing-component/     Module 2: Purchase Requisition & Ordering
├── invoice-component/        Module 3: Invoice Matching & Payment
├── notification-component/   Module 4: Notification, Audit & Process Analytics
├── workflow-component/       Module 5: Workflow & Approval Engine
├── app-springboot/           Spring Boot app: the base app (com.workflow) + Spring wiring for the components
├── app-osgi/                 OSGi launcher: embeds Apache Felix, installs/starts the bundles
├── docker-compose.yml        PostgreSQL for the Spring Boot version
└── README.md
```


## The rule that matters most: shared logic, two wrappings

- **`base-library`** has entities, enums, DTOs and service *interfaces* only. No Spring, no OSGi - plain Java (Lombok and JPA annotations are the only exception, because `app-springboot` needs them for persistence).
- **Each `*-component`** has the real implementation class (e.g. `VendorServiceImpl`) and a repository interface, also plain Java, with dependencies passed in through the constructor. Each component module *is* the OSGi bundle for that component (via `bnd-maven-plugin`) - the same jar is also just a normal dependency for `app-springboot`.
- **`app-springboot`** wires everything with Spring: a `@Configuration` class creates the beans, a Spring Data JPA repository backs persistence with PostgreSQL, and a `@RestController` exposes it.
- **`app-osgi`** wires the *same* implementation classes as OSGi Declarative Services components, backed by a simple in-memory repository (JPA in OSGi is a lot of extra complexity for little benefit at this scale, so this is a deliberate simplification - the report should call this out as a real difference between the two models).

Walk through `vendor-component` + the Vendor wiring in `app-springboot`/`app-osgi` to see the whole pattern end to end before copying it for your own module.

## Prerequisites

- JDK 17
- Maven 3.8+
- Docker (for PostgreSQL, Spring Boot version only - the OSGi version needs nothing but Java/Maven)

## Build everything

```
mvn clean install
```

This compiles every Maven module and runs every test: the business-rule unit tests in each `*-component`, the base app's existing tests, and an integration test for each module in `app-springboot`. No Docker is needed for the tests, since they use an in-memory H2 database.

## Run the Spring Boot version

```
docker compose up -d
cd app-springboot
mvn spring-boot:run
```

Then open Swagger UI: **http://localhost:8080/swagger-ui.html**

### Module 1 (Vendor) endpoints

All live under `/api/vendors`, alongside the original `/api/auth`, `/api/users` and `/api/workflows` endpoints:

| Method | Path | Use case | Role |
|---|---|---|---|
| POST | `/` | Register a vendor (multipart: `name`, `registrationNumber`, `email`, `phone`, `address` fields + `businessRegistration`/`bankDetails` files) | EMPLOYEE |
| POST | `/{id}/approve` | Approve a PENDING vendor (UC1.2) | MANAGER |
| POST | `/{id}/reject` | Reject a PENDING vendor, body `{reason}` (UC1.2) | MANAGER |
| POST | `/{id}/ratings` | Rate an APPROVED vendor, body `{purchaseOrderId, score, comment}` (UC1.3) | EMPLOYEE |
| POST | `/{id}/suspend` | Suspend an APPROVED vendor, body `{reason, endDate}` (UC1.4) | ADMIN |
| POST | `/{id}/blacklist` | Permanently blacklist a vendor, body `{reason}` (UC1.4) | ADMIN |
| POST | `/{id}/reactivate` | Reactivate a SUSPENDED vendor (UC1.4) | ADMIN |
| POST | `/{id}/deliveries` | Record a delivery, body `{purchaseOrderId, expectedDate, receivedDate}` - normally called by Module 2 | EMPLOYEE |
| POST | `/{id}/mismatches` | Record a 3-way match failure, body `{invoiceId, reason}` - normally called by Module 3 | EMPLOYEE |
| GET | `/` | List every vendor | any logged-in user |
| GET | `/approved` | List only APPROVED vendors (Module 2 uses this to pick vendors for quotations) | any logged-in user |
| GET | `/{id}` | Get a single vendor | any logged-in user |
| GET | `/report?vendorId=&from=&to=` | Performance report (UC1.5), `vendorId` omitted means all vendors | MANAGER |
| GET | `/report/pdf?vendorId=&from=&to=` | Same report as a downloadable PDF (OpenPDF) | MANAGER |

A suspended vendor whose end date has passed is reactivated automatically by a daily `@Scheduled` job (`VendorSuspensionScheduler`), not just when `/reactivate` is called manually.

`VendorFallbackConfig` has in-memory fallbacks for `WorkflowService` and `NotificationService` marked `@ConditionalOnMissingBean`. They were used while Modules 4 and 5 were being built. Now that both modules provide a real `@Primary` bean, the fallbacks are switched off.

### Module 5 (Workflow) endpoints

All live under `/api/approvals`. The original `/api/workflows` endpoints still work as before.

| Method | Path | Use case | Role |
|---|---|---|---|
| GET | `/rules` | List approval rules (UC5.1) | ADMIN |
| POST | `/rules` | Add a rule, body `{requestType, department, minAmount, maxAmount, levels: [{approver, timeLimitHours, escalationContact}]}` (UC5.1) | ADMIN |
| PUT | `/rules/{id}` | Change a rule, or switch it off with `active: false` (UC5.1) | ADMIN |
| POST | `/` | Submit a requisition, body `{requisitionId, amount, department}` - normally called by Module 2 (UC5.2) | EMPLOYEE |
| GET | `/pending` | Requests I can decide now, including delegated ones (UC5.3) | MANAGER, ADMIN |
| GET | `/{id}` | One request with its earlier decisions (UC5.3) | the requester, MANAGER, ADMIN |
| POST | `/{id}/approve` | Approve the current level, body `{comment}` (UC5.3) | MANAGER, ADMIN |
| POST | `/{id}/reject` | Reject, comment required (UC5.3) | MANAGER, ADMIN |
| POST | `/{id}/request-changes` | Send back to the requester, comment required (UC5.3) | MANAGER, ADMIN |
| POST | `/delegations` | Delegate my approvals, body `{delegateTo, startDate, endDate, reason}` (UC5.4) | MANAGER, ADMIN |
| POST | `/escalations?asOf=` | Run the overdue check now, or as if it were the `asOf` time, for testing and demos (UC5.5) | ADMIN |

Default rules are added when the rules table is empty: a requisition below RM 5,000 needs a manager, from RM 5,000 it needs a manager and then an administrator, and a vendor needs a manager. `EscalationScheduler` runs the overdue check every hour.

If you ran the app before all five modules were merged, start with a fresh database (`docker compose down -v`), because older rows may point to approval ids that no longer exist.

### Endpoints of the other modules

Each module documents its own endpoints and Gogo commands in the README inside its folder.

| Module | Base path | Details |
|---|---|---|
| 2 Purchasing | `/api/purchasing` | `purchasing-component/README.md` |
| 3 Invoice | `/api/invoices` | `invoice-component/README.md` |
| 4 Notification | `/api/notifications` | `notification-component/README.md` |
| 5 Workflow | `/api/approvals` | the table above and `workflow-component/README.md` |

### Demo script (Spring Boot)

With the app running and Swagger UI open, as an EMPLOYEE/MANAGER/ADMIN user (register one of each via `/api/auth/register`, then use the returned JWT as a Bearer token):

1. **Register** - `POST /api/vendors` (multipart, EMPLOYEE) with a business registration and a bank details file -> vendor comes back `PENDING`.
2. **Approve** - `POST /api/vendors/{id}/approve` (MANAGER) -> vendor becomes `APPROVED`.
3. **Record delivery** - `POST /api/vendors/{id}/deliveries` (EMPLOYEE) with a `purchaseOrderId` -> required before that order can be rated.
4. **Rate** - `POST /api/vendors/{id}/ratings` (EMPLOYEE) for the same `purchaseOrderId` -> vendor's running average rating updates.
5. **Report and PDF** - `GET /api/vendors/report?from=...&to=...` (MANAGER) shows the numbers; `GET /api/vendors/report/pdf?from=...&to=...` downloads the same report as a PDF.
6. **Suspend** - `POST /api/vendors/{id}/suspend` (ADMIN) with a reason and a future `endDate` -> vendor becomes `SUSPENDED`, and reactivates on its own once that date passes (or immediately via `POST /{id}/reactivate`).

To stop: `docker compose down` (add `-v` to also delete the database volume).

## Run the OSGi version

```
mvn -pl app-osgi -am clean package
cd app-osgi
java -jar target/app-osgi.jar target/bundles
```

This embeds Apache Felix, installs Felix SCR, the Gogo shell, `base-library` and all 5 component bundles, starts them all, and drops you into an interactive Gogo shell. Each component bundle registers its own service and its own Gogo commands, with the scopes `vendor`, `purchasing`, `invoice`, `notification` and `workflow`. Useful commands:

- `lb` - list all bundles and confirm they're `ACTIVE`
- `scr:list` - list Declarative Services components and confirm `VendorServiceComponent` is `ACTIVE`
- `inspect cap service com.procureflow.vendor-component` - confirm `VendorService` is registered in the service registry and see who's using it
- `stop <bundle-id>` then `scr:list` again - stop the Vendor bundle on its own and watch its service disappear, without touching any other bundle (this is the "swap a component at runtime" behaviour OSGi gives you that Spring Boot doesn't)
- `start <bundle-id>` - bring it back, and `vendor:list` works again immediately
- `stop 0` - shut the whole framework down

A small demo component (`VendorLookupDemo`, inside `vendor-component`) looks up `VendorService` purely through the service registry (it never imports the implementation class), registers a demo vendor and logs what it finds as soon as the framework starts - that's the "service discovery, live" proof for the report.

Vendor's `@Reference`s to `WorkflowService`/`NotificationService` are `cardinality = OPTIONAL, policy = DYNAMIC`: the bundle runs standalone with Modules 4/5 not installed (it logs a line and skips the call instead of failing), and picks up the real services automatically the moment those bundles start, with no restart needed.

### Gogo commands (Vendor)

Registered by `VendorCommands` in `vendor-component`'s `.osgi` package, scope `vendor`:

| Command | What it does |
|---|---|
| `vendor:list` | List every vendor with id, name, status and rating |
| `vendor:register <name> <regNo>` | Register a vendor (adds two valid dummy documents automatically) |
| `vendor:approve <id>` | Approve a PENDING vendor |
| `vendor:reject <id> <reason>` | Reject a PENDING vendor with a reason |
| `vendor:rate <id> <poId> <score>` | Records a same-day delivery for `<poId>` then rates it (so the demo is one step) |
| `vendor:suspend <id> <days>` | Suspend a vendor for `<days>` days from today |
| `vendor:blacklist <id> <reason>` | Blacklist a vendor permanently |
| `vendor:reactivate <id>` | Reactivate a SUSPENDED vendor (a blacklisted one is refused) |
| `vendor:report` | Print the performance report for every vendor, all time |

### Gogo commands (Workflow)

Registered by `WorkflowCommands`, scope `workflow`. The demo users are `officer1`, `manager1` and `admin1`, as in Module 4.

| Command | What it does |
|---|---|
| `workflow:rules` | List the approval rules |
| `workflow:addrule <department> <min> <max> <approver> [...]` | Add a requisition rule with one level per approver |
| `workflow:submit <requisitionId> <amount> <department> <requester>` | Submit a requisition |
| `workflow:pending <approver>` | List what this user can decide |
| `workflow:status <id>` | Show one approval request |
| `workflow:approve <id> <approver>` | Approve the current level |
| `workflow:reject <id> <approver> <reason>` | Reject |
| `workflow:changes <id> <approver> <reason>` | Request changes |
| `workflow:delegate <approver> <delegateTo> <days> <reason>` | Delegate from today |
| `workflow:escalate <hours>` | Run the overdue check as if that many hours had passed |

### Demo script (OSGi)

From the Gogo shell (commands below are typed one at a time, with the normal pause for DS to settle after the framework starts):

1. **Register** - `vendor:register Acme REG-DEMO-1` -> prints the new vendor id, `PENDING`.
2. **Approve** - `vendor:approve <id>` -> vendor becomes `APPROVED`.
3. **Record delivery** - happens automatically as part of step 4 (`vendor:rate` records the delivery itself).
4. **Rate** - `vendor:rate <id> 1 5` -> rates purchase order `1` with a score of `5`.
5. **Report** - `vendor:report` -> prints average rating, rated orders, deliveries, on-time rate and mismatches for every vendor with activity. (There's no separate PDF command in Gogo - that's a Spring Boot/Swagger-only endpoint.)
6. **Suspend** - `vendor:suspend <id> 5` -> vendor becomes `SUSPENDED` until 5 days from today.

Try `stop <vendor-component bundle-id>` (see it in `lb`) then `scr:list`/`vendor:list` to confirm the Vendor bundle can be stopped and restarted on its own without restarting the framework, then `start <bundle-id>` to bring it back.

## Add a new component (copy the Vendor pattern)

1. Agree your module's method signatures with the group, then fill in the interface already waiting for you in `base-library` (`PurchasingService`, `InvoiceService`, `NotificationService` or `WorkflowService` - the latter two already have a first version of their methods, added for Module 1 to depend on; add the rest of your module's methods alongside them).
2. Add any entities/enums/DTOs your module needs to `base-library`, in your module's own package (e.g. `com.procureflow.purchasing`).
3. In your `*-component` module: a repository interface, an in-memory implementation of it, a `*ServiceImpl` with your business rules (plain Java, constructor injection), and JUnit 5 tests using the in-memory repository as a fake.
4. Add an OSGi wrapper in a `.osgi` sub-package: `@Component(service = YourService.class)` class with an `@Activate` method that builds `new YourServiceImpl(new InMemoryYourRepository())`.
5. In `app-springboot`: a `@Configuration` class wiring real beans (a JPA-backed repository adapter + your `*ServiceImpl`), and a `@RestController`.
6. `app-osgi/pom.xml` already lists all five component bundles, so nothing to add there.

### Checklist before you open a PR

Most of these are things that compile fine but break once all modules are merged.

- **Class names** - use the names in the component diagrams in the report:

  | Module | Controller | Impl | JPA repository | Entity | OSGi component | Gogo commands |
  |---|---|---|---|---|---|---|
  | 2 Purchasing | `PurchasingController` | `PurchasingServiceImpl` | `PurchaseOrderJpaRepository` | `PurchaseOrder` | `PurchasingServiceComponent` | `PurchasingCommands` |
  | 4 Notification | `NotificationController` | `NotificationServiceImpl` | `AuditLogJpaRepository` | `AuditLog` | `NotificationServiceComponent` | `NotificationCommands` |
  | 5 Workflow | `ApprovalController` | `WorkflowServiceImpl` | `ApprovalRequestJpaRepository` | `ApprovalRequest` | `WorkflowServiceComponent` | `WorkflowCommands` |

- **Module 5 controller** - don't call it `WorkflowController`. `com.workflow` already has one on `/api/workflows`, and two beans with the same name stop the app from starting. Use `ApprovalController` on `/api/approvals`.
- **Module 4 entity** - `AuditEntry` in base-library is a `record`, so it can't be a JPA entity. Save `AuditLog` (table `audit_logs`) and map it to `AuditEntry` when returning.
- **Package names in your component** - only use sub-packages like `com.procureflow.<module>.impl` and `com.procureflow.<module>.osgi`. `com.procureflow.<module>` itself belongs to base-library. If your component has a class in that package too, OSGi treats it as private to your bundle and stops importing it, so your interface class can't be found at runtime (NoClassDefFoundError).
- **Entities live in base-library**, in your module's package (same as `com.procureflow.vendor.Vendor`). Repositories and adapters live in `app-springboot` under `com.procureflow.<module>.repository`.
- **Register your packages** in `WorkflowApprovalApplication`: add `com.procureflow.<module>` to `@EntityScan` and `com.procureflow.<module>.repository` to `@EnableJpaRepositories`. Without this your tables and repositories are silently ignored.
- **Add your component to `app-springboot/pom.xml`** (copy the `vendor-component` dependency block).
- **Table names** - don't reuse `users`, `workflows`, `approval_steps` or `approval_history`; `com.workflow` owns them.
- **base-library interfaces** - only add methods. `sendAlert`, `recordAudit`, `getAuditTrail`, `startApproval`, `getStatus`, `approve` and `reject` are already called by Vendor and Invoice, so their signatures must not change.
- **Approvals** - Vendor saves the id returned by `startApproval()` on the vendor, and later calls `approve(id, ...)` / `reject(id, ...)` with that same id when the manager decides. Module 5 must keep that working (return a real id, accept `VENDOR_ONBOARDING` and `PURCHASE_REQUISITION`). Module 2 should do the same: save the id on the requisition and check `getStatus(id)` is approved before generating the PO.
- **Module 2 links** - quotations use `vendorService.listApprovedVendors()`, goods received must call `vendorService.recordDelivery(...)`, and generating a PO calls `notificationService.sendAlert(...)`. Department budgets are seeded at startup (no Create Budget use case).
- **Controllers** need `@SecurityRequirement(name = "bearerAuth")` and `@PreAuthorize("hasRole('EMPLOYEE')")` / `'MANAGER'` / `'ADMIN'` on each endpoint.
- **OSGi references** to other modules are `cardinality = OPTIONAL, policy = DYNAMIC`, so your bundle still starts when the others are stopped.
- `mvn clean install` passes from the root.

## Team rules

- Each member works on their own branch (`module/vendor`, `module/purchasing`, `module/invoice`, `module/notification`, `module/workflow`) and merges through a pull request. Start from an up-to-date master (`git checkout master && git pull`, then `git checkout -b module/<name>`), and don't merge your own PR - Melissa reviews it first.
- Don't delete anything in `com.workflow`; it's the existing system.
- Don't edit another member's `*-component` folder.
- Changes to `base-library` must be announced in the group chat first - everyone depends on it.

## Why we kept `com.workflow`

The brief allowed either keeping the base app's original package (`com.workflow`) or moving it to `com.procureflow.legacy`. We kept `com.workflow` as-is: it's a working, already-deployed app (Render, with a Postman collection referencing its routes), and renaming ~45 files across packages, mappers and tests would have been pure risk for zero functional benefit. It now lives inside `app-springboot`, clearly separated from the new `com.procureflow.*` code living alongside it in the same module.

## Known limitations

- The OSGi version uses in-memory repositories, not PostgreSQL - deliberate, see above.
- Module 1's `/deliveries` and `/mismatches` endpoints (Spring Boot) and the automatic delivery recording in `vendor:rate` (OSGi) are still there, so Module 1 can be demoed on its own. In the full flow, Module 2 records deliveries and Module 3 records mismatches.
- Modules only depend on each other's interfaces. In OSGi, the `@Reference`s are optional and dynamic, so each bundle runs with or without the others installed.
- The OSGi version has no PDF library installed, so the monthly report of Module 4 is printed in the shell instead.
- Vendor endpoints are locked down by role (see the table above) via `@PreAuthorize` on `VendorController`.
