package com.example.notification;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class SmsCallbackService {

    private final ExecutorService executor;
    private final long callTimeoutMs;

    // Stub: in real code, a Dropwizard-managed HttpClient pointed at the
    // configured SMS provider URL.
    // private final HttpClient httpClient;

    public SmsCallbackService(int threadPoolSize, long callTimeoutMs) {
        this.executor = Executors.newFixedThreadPool(threadPoolSize);
        this.callTimeoutMs = callTimeoutMs;
    }

    public CompletableFuture<String> sendAsync(String phone, String body) {
        return CompletableFuture
                .supplyAsync(
                        () -> {
                            // Stub: HttpResponse resp = httpClient.execute(POST ...);
                            return "sms_" + System.nanoTime();
                        },
                        executor)
                .orTimeout(callTimeoutMs, TimeUnit.MILLISECONDS);
    }
}
