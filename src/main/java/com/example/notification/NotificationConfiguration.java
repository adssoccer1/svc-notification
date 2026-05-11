package com.example.notification;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.dropwizard.Configuration;

public class NotificationConfiguration extends Configuration {

    @JsonProperty("dispatcher")
    private DispatcherConfig dispatcher = new DispatcherConfig();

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
        public int threadPoolSize = 1024;

        /** Per-send cap; enforced in {@link SmsCallbackService#sendAsync}. */
        @JsonProperty
        public long timeoutMs = 15000;
    }
}
