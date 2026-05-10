package com.example.notification;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class SmsCallbackService {

    // ANTI-PATTERN: 50-thread executor for outbound HTTP calls to the SMS
    // provider. Same bottleneck shape as svc-payment's
    // ProcessorCallbackService — fixed small pool, no per-request timeout.
    private final ExecutorService executor;

    // Stub: in real code, a Dropwizard-managed HttpClient pointed at the
    // configured SMS provider URL.
    // private final HttpClient httpClient;

    public SmsCallbackService(int threadPoolSize) {
        this.executor = Executors.newFixedThreadPool(threadPoolSize);
    }

    public CompletableFuture<String> sendAsync(String phone, String body) {
        return CompletableFuture.supplyAsync(() -> {
            // ANTI-PATTERN: synchronous outbound HTTP call with no enforced
            // per-request timeout. A slow provider holds this thread for
            // tens of seconds, multiplied across all 50 threads in the pool.
            //
            //   HttpResponse resp = httpClient.execute(POST sms.provider.url ...);
            //   return resp.getProviderId();
            return "sms_" + System.nanoTime();
        }, executor);
    }
}
