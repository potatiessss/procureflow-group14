# invoice-component

**Owner:** Ng Yu Heng
**Module:** 3 - Invoice Matching & Payment
**Status:** Implemented (Spring Boot REST/JPA + OSGi DS & Gogo shell)

## Use cases

- Capture a vendor invoice (validates approved vendor via Module 1 `VendorService`)
- Perform 3-way match using PO and goods receipt data from the request (flags mismatches, records them in Module 1, and alerts managers via Module 4 `INVOICE_MISMATCH`)
- Resolve flagged invoice mismatches (override or reject; records audit trail via Module 4)
- Schedule payment by due date
- Record payment (marks invoice `PAID` and records audit trail via Module 4)

## Architecture & wiring

- **Core service:** `InvoiceServiceImpl` (plain Java, no framework dependencies) with `InvoiceRepository` / `PaymentRepository` interfaces and in-memory implementations.
- **Spring Boot (`app-springboot`):** `InvoiceConfig` wires `InvoiceService` with JPA repository adapters, `VendorService`, and `NotificationService`. `InvoiceController` exposes `/api/invoices` with Swagger `bearerAuth` and role-based access control.
- **OSGi (`invoice-component`):** `InvoiceServiceComponent` registers `InvoiceService` via Declarative Services with optional references to `VendorService` and `NotificationService` (`policy = DYNAMIC`). `InvoiceCommands` registers Gogo shell commands under scope `invoice`.

## REST endpoints (`/api/invoices`)

- `POST /api/invoices` — Capture invoice (`EMPLOYEE`)
- `POST /api/invoices/{id}/match` — Perform 3-way match (`EMPLOYEE`)
- `GET /api/invoices` — List invoices, optional `?status=` (`EMPLOYEE`, `ADMIN`, `MANAGER`)
- `GET /api/invoices/{id}` — Get invoice by ID (`EMPLOYEE`, `ADMIN`, `MANAGER`)
- `POST /api/invoices/{id}/resolve-mismatch` — Resolve mismatch (`ADMIN`, `MANAGER`)
- `POST /api/invoices/{id}/schedule-payment` — Schedule payment (`MANAGER`)
- `GET /api/invoices/{id}/payment` — Get payment by invoice ID (`EMPLOYEE`, `ADMIN`, `MANAGER`)
- `GET /api/invoices/payments` — List payments (`EMPLOYEE`, `ADMIN`, `MANAGER`)
- `POST /api/invoices/payments/{paymentId}/record` — Record payment (`ADMIN`, `MANAGER`)

## OSGi Gogo commands (`scope=invoice`)

- `invoice:capture <invoiceNumber> <vendorId> <poId> <qty> <unitPrice> <invoiceDate> <dueDate>`
- `invoice:match <invoiceId> <goodsReceiptId> <poQty> <poUnitPrice> <receivedQty>`
- `invoice:resolve <invoiceId> <true|false> <notes...>`
- `invoice:schedule <invoiceId> <scheduledDate> <paymentMethod>`
- `invoice:pay <paymentId> <paymentReference>`
- `invoice:get <invoiceId>`
- `invoice:list`
- `invoice:status <CAPTURED|MATCHED|MISMATCH_FLAGGED|REJECTED|PAYMENT_SCHEDULED|PAID>`
- `invoice:payment <invoiceId>`
- `invoice:payments`

## Testing

- **Unit:** `invoice-component/src/test/java/com/procureflow/invoice/impl/InvoiceServiceImplTest.java` (13 tests)
- **Integration:** `app-springboot/src/test/java/com/procureflow/invoice/InvoiceIntegrationTest.java` (3 tests)
- **System:** Manual end-to-end runs via Swagger UI (Spring Boot) and Gogo shell (OSGi)
