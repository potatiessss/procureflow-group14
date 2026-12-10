# workflow-component

**Owner:** Aysheh Ahmad
**Module:** 5 - Workflow & Approval Engine
**Status:** Modified from the base app (not yet implemented - placeholder only)

## Use cases

- Amount-based approver routing
- Approve, reject or request changes
- Delegate approval
- Auto-escalation after an SLA deadline
- Approval chain per department

## How to build this out

Copy the pattern from `vendor-component`. This module is a modification of the base app's existing multi-level approval workflow - `app-springboot`'s legacy `com.workflow.service.WorkflowService`/`WorkflowServiceImpl` is the starting point to extract and extend here, not something to build from scratch.

1. Agree the `WorkflowService` method signatures with the group, then fill them in at `base-library/src/main/java/com/procureflow/workflow/WorkflowService.java` (currently an empty interface with a TODO).
2. Add the entities/DTOs this module needs to `base-library` (e.g. `ApprovalRoute`, `Delegation`).
3. In this module, add a `WorkflowRepository` interface, an `InMemoryWorkflowRepository`, a `WorkflowServiceImpl` with the real business rules, and JUnit 5 tests.
4. Add an OSGi wrapper under `com.procureflow.workflow.osgi` (`@Component(service = WorkflowService.class)`).
5. Wire it into `app-springboot` (a `@Configuration` class + a `@RestController`) and into `app-osgi` (add this module as a dependency so its bundle gets picked up by the launcher).

Please announce any changes to `base-library` in the group chat first - other members depend on it too.
