package com.venu.Metricscollector;

import com.venu.Metricscollector.datadog.DatadogLogClient;
import com.venu.Metricscollector.model.MetricLog;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class DatadogLogClientTests {

    @Test
    void forwardsLogsToDatadogWhenConfigured() {
        RestClient.Builder restClientBuilder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restClientBuilder).build();
        DatadogLogClient client = new DatadogLogClient(
                restClientBuilder, "test-api-key", "datadoghq.com", "metricscollector");

        server.expect(requestTo("https://http-intake.logs.datadoghq.com/api/v2/logs"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("DD-API-KEY", "test-api-key"))
                .andExpect(content().json("[{\"ddsource\":\"checkout\",\"service\":\"metricscollector\","
                        + "\"status\":\"warn\",\"message\":\"retry requested\","
                        + "\"timestamp\":\"2023-11-14T22:13:20Z\",\"type\":\"event\"}]"))
                .andRespond(withSuccess());

        client.publish(List.of(metricLog()));

        server.verify();
    }

    @Test
    void ignoresDatadogFailuresSoSavedLogsAreUnaffected() {
        RestClient.Builder restClientBuilder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(restClientBuilder).build();
        DatadogLogClient client = new DatadogLogClient(
                restClientBuilder, "test-api-key", "datadoghq.com", "metricscollector");
        server.expect(requestTo("https://http-intake.logs.datadoghq.com/api/v2/logs"))
                .andRespond(withServerError());

        assertDoesNotThrow(() -> client.publish(List.of(metricLog())));

        server.verify();
    }

    private MetricLog metricLog() {
        MetricLog metricLog = new MetricLog();
        metricLog.setSource("checkout");
        metricLog.setType("event");
        metricLog.setLevel("warn");
        metricLog.setMessage("retry requested");
        metricLog.setTimestamp(1_700_000_000_000L);
        return metricLog;
    }
}