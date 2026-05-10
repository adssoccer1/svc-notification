package com.example.notification;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class NotificationDispatcher {

    // Dispatcher worker pool (typically large): pulls pending notifications,
    // submits processOne per item; processOne hands off to SMS without blocking.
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
        // Non-blocking handoff: dispatcher worker returns immediately; SMS work
        // runs on the callback executor; markSent runs when the future completes.
        smsCallbackService
                .sendAsync(n.phone, n.body)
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
