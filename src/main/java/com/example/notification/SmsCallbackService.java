package com.example.notification;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class SmsCallbackService {

    private final ExecutorService executor;
    private final long timeoutMs;

    // Stub: in real code, a Dropwizard-managed HttpClient pointed at the
    // configured SMS provider URL.
    // private final HttpClient httpClient;

    public SmsCallbackService(int threadPoolSize, long timeoutMs) {
        this.executor = Executors.newFixedThreadPool(threadPoolSize);
        this.timeoutMs = timeoutMs;
    }

    public CompletableFuture<String> sendAsync(String phone, String body) {
        return CompletableFuture
                .supplyAsync(
                        () -> {
                            // Stub: synchronous outbound HTTP with provider-level
                            // timeouts would live here.
                            //   HttpResponse resp = httpClient.execute(POST sms.provider.url ...);
                            //   return resp.getProviderId();
                            return "sms_" + System.nanoTime();
                        },
                        executor)
                .orTimeout(timeoutMs, TimeUnit.MILLISECONDS);
    }
}
