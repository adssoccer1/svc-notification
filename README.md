# svc-notification

Sample Spring Boot worker service. **Contains the same planted bug as `svc-payment`, in a different code shape** — a scheduled worker rather than a REST API.

## Bug

`NotificationDispatcher.java` configures HikariCP with `maximumPoolSize=10` and no timeouts. Inside `dispatchPending()`, each row in the work queue triggers a synchronous SMS gateway call (`SmsGateway.sendBlocking`) inside the connection scope, holding the DB connection for the full duration of the upstream call.

This service tests whether the orchestrator's scanner matches on **structural shape** (Hikari + small pool + no timeouts + sync downstream call inside connection scope) rather than literal code copy.

## Expected orchestrator behavior

`HIGH_CONFIDENCE_MATCH` → spawn Cloud Agent → open draft remediation PR.
