# purchasing-component

**Owner:** Saufi Husna
**Module:** 2 - Purchase Requisition & Ordering
**Status:** New (not yet implemented - placeholder only)

## Use cases

- Submit a requisition with a budget check
- Compare 3 vendor quotations
- Auto-create a PO from an approved requisition
- Record goods received
- Cancel an order and release the budget

## How to build this out

Copy the pattern from `vendor-component`:

1. Agree the `PurchasingService` method signatures with the group, then fill them in at `base-library/src/main/java/com/procureflow/purchasing/PurchasingService.java` (currently an empty interface with a TODO).
2. Add the entities/DTOs this module needs to `base-library` (e.g. `Requisition`, `PurchaseOrder`).
3. In this module, add a `PurchasingRepository` interface, an `InMemoryPurchasingRepository`, a `PurchasingServiceImpl` with the real business rules, and JUnit 5 tests.
4. Add an OSGi wrapper under `com.procureflow.purchasing.osgi` (`@Component(service = PurchasingService.class)`).
5. Wire it into `app-springboot` (a `@Configuration` class + a `@RestController`) and into `app-osgi` (add this module as a dependency so its bundle gets picked up by the launcher).

Please announce any changes to `base-library` in the group chat first - other members depend on it too.
