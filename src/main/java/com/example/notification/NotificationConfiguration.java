package com.example.notification;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.dropwizard.Configuration;

public class NotificationConfiguration extends Configuration {

    // ANTI-PATTERN: "big pipe" — dispatcher worker pool. 1024 threads pull
    // pending notifications and fan out to the SMS callback executor below.
    @JsonProperty("dispatcher")
    private DispatcherConfig dispatcher = new DispatcherConfig();

    // ANTI-PATTERN: "small pipe" — SMS callback executor, 20:1 mismatch with
    // the dispatcher pool above. Combined with the synchronous future.get()
    // (no timeout) in NotificationDispatcher.processOne(), this is the same
    // thread pool exhaustion shape as svc-payment, expressed in a worker
    // context rather than a request handler.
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
        // NOTE: read but never enforced as a per-call timeout — see
        // NotificationDispatcher.processOne() and SmsCallbackService.sendAsync().
        @JsonProperty
        public long timeoutMs = 15000;
    }
}
