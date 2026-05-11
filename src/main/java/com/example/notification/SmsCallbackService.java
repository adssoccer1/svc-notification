package com.example.notification;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class SmsCallbackService {

    // ANTI-PATTERN: 50-thread executor for outbound HTTP calls to the SMS
    // provider. Same bottleneck shape as svc-payment's
    // ProcessorCallbackService — fixed small pool, no per-request timeout.
    private final ExecutorService executor;
    private final HttpClient httpClient;
    private final URI smsSendUri;
    private final long requestTimeoutMs;

    public SmsCallbackService(int threadPoolSize) {
        this(
                threadPoolSize,
                HttpClient.newBuilder()
                        .connectTimeout(Duration.ofSeconds(10))
                        .build(),
                URI.create(System.getenv().getOrDefault("SMS_PROVIDER_URL", "http://127.0.0.1:18080/sms")),
                Long.parseLong(System.getenv().getOrDefault("SMS_REQUEST_TIMEOUT_MS", "15000")));
    }

    public SmsCallbackService(int threadPoolSize, HttpClient httpClient, URI smsSendUri, long requestTimeoutMs) {
        this.executor = Executors.newFixedThreadPool(threadPoolSize);
        this.httpClient = httpClient;
        this.smsSendUri = smsSendUri;
        this.requestTimeoutMs = requestTimeoutMs;
    }

    public Future<String> sendAsync(String phone, String body) {
        return executor.submit(() -> sendSync(phone, body));
    }

    private String sendSync(String phone, String body) throws IOException, InterruptedException {
        String json = "{\"phone\":\"" + jsonEscape(phone) + "\",\"body\":\"" + jsonEscape(body) + "\"}";
        HttpRequest request =
                HttpRequest.newBuilder(smsSendUri)
                        .timeout(Duration.ofMillis(requestTimeoutMs))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(json))
                        .build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        int code = response.statusCode();
        if (code >= 200 && code < 300) {
            String respBody = response.body();
            if (respBody != null && !respBody.isBlank()) {
                return respBody;
            }
            return "sms_" + System.nanoTime();
        }
        throw new IOException("SMS provider returned HTTP " + code);
    }

    private static String jsonEscape(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
