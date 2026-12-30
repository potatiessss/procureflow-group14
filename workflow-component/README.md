# workflow-component

**Owner:** Aysheh Ahmad
**Module:** 5 - Workflow & Approval Engine
**Status:** Built, modified from the base app's multi-level approval workflow

## Use cases

- UC5.1 Configure Approval Rules
- UC5.2 Submit for Approval
- UC5.3 Process Approval Decision
- UC5.4 Delegate Approval Authority
- UC5.5 Escalate Overdue Approval

## Using it from another module

Call `startApproval(...)` and save the returned id, then check `getStatus(id)`. Call it again with the same request type and record id after changes were requested; the id stays the same.

The endpoints and Gogo commands are listed in the main README.
