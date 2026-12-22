package com.venu.Metricscollector.datadog;

import com.venu.Metricscollector.model.MetricLog;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class DatadogLogClient {

    private static final Logger log = LoggerFactory.getLogger(DatadogLogClient.class);

    private final String apiKey;
    private final String service;
    private final String intakeUrl;
    private final RestClient restClient;

    public DatadogLogClient(
            RestClient.Builder restClientBuilder,
            @Value("${datadog.api-key:}") String apiKey,
            @Value("${datadog.site:datadoghq.com}") String site,
            @Value("${datadog.service:${spring.application.name}}") String service) {
        this.apiKey = apiKey;
        this.service = service;
        this.intakeUrl = "https://http-intake.logs." + site + "/api/v2/logs";
        this.restClient = restClientBuilder.build();
    }

    public void publish(List<MetricLog> metricLogs) {
        if (apiKey.isBlank() || metricLogs.isEmpty()) {
            return;
        }

        List<Map<String, Object>> payload = new ArrayList<>();
        for (MetricLog metricLog : metricLogs) {
            Map<String, Object> logEntry = new HashMap<>();
            logEntry.put("ddsource", metricLog.getSource());
            logEntry.put("service", service);
            logEntry.put("status", metricLog.getLevel());
            logEntry.put("message", metricLog.getMessage());
            logEntry.put("timestamp", Instant.ofEpochMilli(metricLog.getTimestamp()).toString());
            logEntry.put("type", metricLog.getType());
            payload.add(logEntry);
        }

        try {
            restClient.post()
                    .uri(intakeUrl)
                    .header("DD-API-KEY", apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException exception) {
            log.warn("Could not forward {} metric log record(s) to Datadog; records remain stored in MySQL",
                    metricLogs.size(), exception);
        }
    }
}