# svc-notification

Sample Dropwizard notification worker. **Contains the same planted thread pool exhaustion bug as `svc-payment`, in a different code shape** — a scheduled dispatcher rather than a JAX-RS resource.

## Bug

Identical "big pipe / small pipe" mismatched thread pools with a synchronous blocking handoff:

- **Big pipe**: dispatcher worker pool (`dispatcher.threadPoolSize: 1024`)
- **Small pipe**: SMS callback executor (`smsCallback.threadPoolSize: 50`, ratio 20:1)

In `NotificationDispatcher.processOne()`, a dispatcher worker submits to the SMS callback executor and calls **`future.get()` with no timeout**. When the SMS provider is slow, the 50-thread callback pool saturates; dispatcher workers pile up blocked on `future.get()`; eventually all 1024 dispatcher threads are tied up and the queue grows unbounded.

The unifying anti-pattern: **thread pool exhaustion** caused by **synchronous blocking** (`future.get` without timeout) across a producer/consumer pool size mismatch.

## Files of interest

| File | Role |
| --- | --- |
| `config.yml` | Mismatched pool sizes (1024 dispatcher vs 50 SMS callback) |
| `src/main/java/com/example/notification/NotificationConfiguration.java` | Dropwizard config class declaring both pool sizes |
| `src/main/java/com/example/notification/NotificationDispatcher.java` | Worker — site of the synchronous `future.get()` blocking call |
| `src/main/java/com/example/notification/SmsCallbackService.java` | Owns the 50-thread executor that backs the callback pool |

## Expected orchestrator behavior

`HIGH_CONFIDENCE_MATCH` → spawn Cloud Agent → open draft remediation PR. Tests structural matching: same bug, different shell (worker vs JAX-RS resource).
