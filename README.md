# ProcureFlow

ProcureFlow is a procure-to-pay automation platform built for WIF3006 (Component-Based Software Engineering), Universiti Malaya, Semester 1 2026/2027, by Group 14.

The same business logic is implemented **once**, in plain Java, and wrapped two different ways so the group can compare component models in the final report:

1. **Spring Boot** (`app-springboot`) - dependency injection via `@Bean`/`@Autowired`, configuration via `application.yml` + profiles, one classloader, a fat JAR.
2. **OSGi** (`app-osgi`, running on Apache Felix) - dependency injection via Declarative Services (`@Component`/`@Reference`), configuration via bundle manifests, one classloader *per bundle*, services found at runtime through the OSGi service registry.

## What's in this repo

This project started from [DeepsanBhandari/workflow-approval-system](https://github.com/DeepsanBhandari/workflow-approval-system), an approved base app with JWT auth, roles (Employee/Manager/Admin), a multi-level approval workflow and an audit trail. That code now lives inside `app-springboot` under its original package, `com.workflow` (see [Why we kept `com.workflow`](#why-we-kept-comworkflow) below). All credit for that original implementation goes to its author.

On top of that base, five modules are being added, one per group member:

| # | Module | Owner | Status |
|---|--------|-------|--------|
| 1 | Vendor Management | Melissa (group leader) | **Built** - reference pattern |
| 2 | Purchase Requisition & Ordering | Saufi Husna | Placeholder |
| 3 | Invoice Matching & Payment | Ng Yu Heng | Placeholder |
| 4 | Notification, Audit & Process Analytics | Tiew Yi Xu | Placeholder (modified from base app) |
| 5 | Workflow & Approval Engine | Aysheh Ahmad | Placeholder (modified from base app) |

## Structure

```
procureflow/
├── pom.xml                   parent POM: Java 17, dependency/plugin versions, lists all modules
├── base-library/             shared entities, enums, DTOs and service INTERFACES only - plain Java
├── vendor-component/         Module 1: Vendor Management (built - copy this pattern)
├── purchasing-component/     Module 2: Purchase Requisition & Ordering (placeholder)
├── invoice-component/        Module 3: Invoice Matching & Payment (placeholder)
├── notification-component/   Module 4: Notification, Audit & Process Analytics (placeholder)
├── workflow-component/       Module 5: Workflow & Approval Engine (placeholder)
├── app-springboot/           Spring Boot app: the base app (com.workflow) + Spring wiring for the components
├── app-osgi/                 OSGi launcher: embeds Apache Felix, installs/starts the bundles
├── docker-compose.yml        PostgreSQL for the Spring Boot version
└── README.md
```

See `CLAUDE.md` (kept local, not committed - see [Team rules](#team-rules)) for the detailed architecture rules behind this structure.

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

This compiles all 8 modules and runs every test (business-rule unit tests in `vendor-component`, the base app's existing tests, and a Vendor integration test - all green with no Docker needed, since tests use an in-memory H2 database).

## Run the Spring Boot version

```
docker compose up -d
cd app-springboot
mvn spring-boot:run
```

Then open Swagger UI: **http://localhost:8080/swagger-ui.html**

Vendor endpoints live under `/api/vendors` (register, approve, reject, rate, suspend, reinstate, blacklist, get, list, performance-report) alongside the original `/api/auth`, `/api/users` and `/api/workflows` endpoints. Every Vendor endpoint except `get`/`list` requires a logged-in user with the matching role:

| Action | Role |
|---|---|
| register, rate | EMPLOYEE |
| approve, reject (onboarding decision), suspend, reinstate, performance-report (report) | MANAGER |
| blacklist | ADMIN |

To stop: `docker compose down` (add `-v` to also delete the database volume).

## Run the OSGi version

```
mvn -pl app-osgi -am clean package
cd app-osgi
java -jar target/app-osgi.jar target/bundles
```

This embeds Apache Felix, installs Felix SCR, the Gogo shell, `base-library` and all 5 component bundles, starts them all, and drops you into an interactive Gogo shell. Modules 2-5 are still placeholders with no components of their own, but they're already real, installable OSGi bundles via `bnd-maven-plugin`, so all 5 members show up `ACTIVE` - only `vendor-component` registers an actual service so far. Useful commands:

- `lb` - list all bundles and confirm they're `ACTIVE`
- `scr:list` - list Declarative Services components and confirm `VendorServiceComponent` is `ACTIVE`
- `inspect cap service com.procureflow.vendor-component` - confirm `VendorService` is registered in the service registry and see who's using it
- `stop <bundle-id>` then `scr:list` again - stop the Vendor bundle on its own and watch its service disappear, without touching any other bundle (this is the "swap a component at runtime" behaviour OSGi gives you that Spring Boot doesn't)
- `start <bundle-id>` - bring it back
- `stop 0` - shut the whole framework down

A small demo component (`VendorLookupDemo`, inside `vendor-component`) looks up `VendorService` purely through the service registry (it never imports the implementation class) and logs what it finds as soon as the framework starts - that's the "service discovery, live" proof for the report.

## Add a new component (copy the Vendor pattern)

1. Agree your module's method signatures with the group, then fill in the empty interface already waiting for you in `base-library` (`PurchasingService`, `InvoiceService`, `NotificationService` or `WorkflowService`).
2. Add any entities/enums/DTOs your module needs to `base-library`, in your module's own package (e.g. `com.procureflow.purchasing`).
3. In your `*-component` module: a repository interface, an in-memory implementation of it, a `*ServiceImpl` with your business rules (plain Java, constructor injection), and JUnit 5 tests using the in-memory repository as a fake.
4. Add an OSGi wrapper in a `.osgi` sub-package: `@Component(service = YourService.class)` class with an `@Activate` method that builds `new YourServiceImpl(new InMemoryYourRepository())`.
5. In `app-springboot`: a `@Configuration` class wiring real beans (a JPA-backed repository adapter + your `*ServiceImpl`), and a `@RestController`.
6. In `app-osgi/pom.xml`: add your component as a dependency so `maven-dependency-plugin` copies its bundle into `target/bundles/` too.

## Team rules

- Each member works on their own branch (`module/vendor`, `module/purchasing`, `module/invoice`, `module/notification`, `module/workflow`) and merges through a pull request.
- Don't edit another member's `*-component` folder.
- Changes to `base-library` must be announced in the group chat first - everyone depends on it.

## Why we kept `com.workflow`

The brief allowed either keeping the base app's original package (`com.workflow`) or moving it to `com.procureflow.legacy`. We kept `com.workflow` as-is: it's a working, already-deployed app (Render, with a Postman collection referencing its routes), and renaming ~45 files across packages, mappers and tests would have been pure risk for zero functional benefit. It now lives inside `app-springboot`, clearly separated from the new `com.procureflow.*` code living alongside it in the same module.

## Known limitations

- The OSGi version uses an in-memory repository, not PostgreSQL - deliberate, see above.
- Modules 2-5 are placeholders (empty interface + README describing their use cases) - not yet implemented. Their bundles are wired into `app-osgi` and run `ACTIVE`, but register no services yet.
- Vendor endpoints are now locked down by role (see the table above) via `@PreAuthorize` on `VendorController`.
