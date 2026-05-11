package com.example.notification;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class NotificationDispatcher {

    // "Big pipe" — many dispatcher worker threads pulling pending
    // notifications from the queue. They no longer block on the SMS callback
    // pool; see processOne().
    private final ExecutorService dispatcherPool;

    private final SmsCallbackService smsCallbackService;

    private final ScheduledExecutorService scheduler =
            Executors.newSingleThreadScheduledExecutor();

    public NotificationDispatcher(int dispatcherThreadPoolSize,
                                  SmsCallbackService smsCallbackService) {
        this.dispatcherPool = Executors.newFixedThreadPool(dispatcherThreadPoolSize);
        this.smsCallbackService = smsCallbackService;
    }

    public void start() {
        scheduler.scheduleWithFixedDelay(this::dispatchPending, 0, 5, TimeUnit.SECONDS);
    }

    private void dispatchPending() {
        for (PendingNotification n : loadPending()) {
            dispatcherPool.submit(() -> processOne(n));
        }
    }

    private void processOne(PendingNotification n) {
        // Async handoff: the dispatcher worker returns immediately; completion
        // (including markSent) runs on the SMS callback executor after the
        // outbound work finishes, so a saturated callback pool cannot pin
        // every dispatcher thread on a blocking future.get().
        smsCallbackService
                .sendAsync(n.phone, n.body)
                .orTimeout(15, TimeUnit.SECONDS)
                .whenComplete((providerId, ex) -> {
                    if (ex != null) {
                        // log & retry on next dispatch tick
                        return;
                    }
                    markSent(n.id, providerId);
                });
    }

    // Stubs — these would hit Postgres in real life.
    private List<PendingNotification> loadPending() { return List.of(); }
    private void markSent(long id, String providerId) { /* ... */ }

    public static class PendingNotification {
        public long id;
        public String phone;
        public String body;
    }
}
