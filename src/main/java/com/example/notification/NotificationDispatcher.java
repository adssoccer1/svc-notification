package com.example.notification;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class NotificationDispatcher {

    // ANTI-PATTERN: "big pipe" — 1024 dispatcher worker threads pulling
    // pending notifications from the queue. Each one will block
    // synchronously on the SMS callback pool below.
    private final ExecutorService dispatcherPool;

    private final SmsCallbackService smsCallbackService;

    private final ConcurrentMap<Long, PendingNotification> pendingById = new ConcurrentHashMap<>();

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
        // The current execution thread is one of the 1024 dispatcher workers
        // — the "big pipe".

        // ANTI-PATTERN: synchronous handoff to the 50-thread SMS callback
        // executor.
        Future<String> providerFuture =
                smsCallbackService.sendAsync(n.phone, n.body);

        try {
            // ANTI-PATTERN: future.get() with NO timeout. When the SMS
            // provider is slow, all 50 callback threads stall, then all
            // 1024 dispatcher workers stall waiting here, then the queue
            // grows unbounded and the service is effectively dead.
            // Identical structural shape to PaymentResource.charge() in
            // svc-payment — same producer/consumer pool mismatch + sync
            // blocking handoff — just expressed in a worker rather than a
            // JAX-RS resource.
            String providerId = providerFuture.get();
            markSent(n.id, providerId);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (ExecutionException e) {
            // log & retry on next dispatch tick
        }
    }

    private List<PendingNotification> loadPending() {
        return new ArrayList<>(pendingById.values());
    }

    private void markSent(long id, String providerId) {
        Objects.requireNonNull(providerId, "providerId");
        pendingById.remove(id);
    }

    public static class PendingNotification {
        public long id;
        public String phone;
        public String body;
    }
}
