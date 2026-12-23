# Architecture Decisions

### Payment flow in `PaymentCommandService`
The charge happens at an external provider. If the database save fails after that, the money is already taken - rollback cant undo that.
- T1 starts on `pay()`
- `PaymentAttemptStarter.start()` - T2 `REQUIRES_NEW` (so `PROCESSING` commits even if T1 rolls back) takes a pessimistic lock on the payment, sets status PROCESSING, commits.
- Back to T1 - provider is called (charge)
- `completeAttempt` applies the result to the payment (attempt success/failure, status PAID/FAILED)
- `saveCompletedAttempt` - saves to DB
- If the save fails, T1 rolls back -> `PROCESSING` stays -> a `CRITICAL` log line with payment id, orderId, provider, transactionId -> manual intervention

A second concurrent attempt waits on the lock, then sees `PROCESSING` and fails, so no double charge.

### Outbox
An event implements the `OutboxEvent` interface if it must not be lost.
- Once a domain event is sent to `OutboxEventPublisher` it checks if the event implements `OutboxEvent` interface. If it does, it is written to the database.
- Later via `OutboxScheduler`, events(100 at a time) is published through `OutboxItemProcessor`. 
  - Once successfully published via Spring's `ApplicationEventPublisher`, it is marked as success. 
  - If failure happens, failure count is incremented. After 3rd failure it is marked as failure and an error is thrown to log the event data. 

I built it to learn domain events and the outbox pattern and to avoid the service injecting many use-case dependencies.
So a failed event is visible for manual follow-up.

### ParcelStatus: used by TaskItem and Parcel
Parcel lifecycle (system-driven):
WAITING_FOR_PAYMENT -> PICKING_UP -> PICKED_UP -> DELIVERING -> DELIVERED

TaskItem workflow(courier-driven):
PICKING_UP -> PICKED_UP | FAILED_PICKUP
DELIVERING -> DELIVERED | FAILED_DELIVERY

Both use ParcelStatus enum. TaskItem is a snapshot, not the real Parcel.