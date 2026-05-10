package com.example.notification;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.dropwizard.Configuration;

public class NotificationConfiguration extends Configuration {

    @JsonProperty("dispatcher")
    private DispatcherConfig dispatcher = new DispatcherConfig();

    // Outbound SMS executor. Dispatcher workers use async CompletableFuture
    // completion instead of blocking future.get(), so callback pool saturation
    // does not exhaust the dispatcher pool.
    @JsonProperty("smsCallback")
    private SmsCallbackConfig smsCallback = new SmsCallbackConfig();

    public DispatcherConfig getDispatcher() { return dispatcher; }
    public SmsCallbackConfig getSmsCallback() { return smsCallback; }

    public static class DispatcherConfig {
        @JsonProperty
        public int threadPoolSize = 1024;
    }

    public static class SmsCallbackConfig {
        @JsonProperty
        public int threadPoolSize = 50;
        // For provider HTTP client per-call timeout when wired in production.
        @JsonProperty
        public long timeoutMs = 15000;
    }
}
