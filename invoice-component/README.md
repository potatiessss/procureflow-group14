# invoice-component

**Owner:** Ng Yu Heng
**Module:** 3 - Invoice Matching & Payment
**Status:** New (not yet implemented - placeholder only)

## Use cases

- Capture a vendor invoice
- 3-way match (PO, goods received, invoice)
- Flag and resolve mismatches
- Schedule payment by due date
- Record payment and close the order

## How to build this out

Copy the pattern from `vendor-component`:

1. Agree the `InvoiceService` method signatures with the group, then fill them in at `base-library/src/main/java/com/procureflow/invoice/InvoiceService.java` (currently an empty interface with a TODO).
2. Add the entities/DTOs this module needs to `base-library` (e.g. `Invoice`, `Payment`).
3. In this module, add an `InvoiceRepository` interface, an `InMemoryInvoiceRepository`, an `InvoiceServiceImpl` with the real business rules, and JUnit 5 tests.
4. Add an OSGi wrapper under `com.procureflow.invoice.osgi` (`@Component(service = InvoiceService.class)`).
5. Wire it into `app-springboot` (a `@Configuration` class + a `@RestController`) and into `app-osgi` (add this module as a dependency so its bundle gets picked up by the launcher).

Please announce any changes to `base-library` in the group chat first - other members depend on it too.
