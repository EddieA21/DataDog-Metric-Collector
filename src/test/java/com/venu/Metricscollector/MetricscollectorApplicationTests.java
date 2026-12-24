package com.venu.Metricscollector;

import com.venu.Metricscollector.repository.MetricLogRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
@SpringBootTest
@ActiveProfiles("test")
class MetricscollectorApplicationTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private MetricLogRepository metricLogRepository;

	@BeforeEach
	void clearMetrics() {
		metricLogRepository.deleteAll();
	}

	@Test
	void storesAndReturnsMetricLogs() throws Exception {
		MvcResult result = mockMvc.perform(post("/api/metrics")
					.header("X-Service-Token", "test-metrics-service-token-long-enough-for-test")
					.contentType(MediaType.APPLICATION_JSON)
					.content("[{\"source\":\"checkout\",\"type\":\"counter\",\"level\":\"info\",\"message\":\"order created\",\"timestamp\":1}]"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$[0].id").exists())
				.andExpect(jsonPath("$[0].source").value("checkout"))
				.andReturn();
		Number timestamp = JsonPath.read(result.getResponse().getContentAsString(), "$[0].timestamp");
		assertTrue(timestamp.longValue() > 1);

		mockMvc.perform(get("/api/metrics/source/checkout")
					.header("X-Service-Token", "test-metrics-service-token-long-enough-for-test"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].message").value("order created"));
	}

	@Test
	void rejectsInvalidMetricLogs() throws Exception {
		mockMvc.perform(post("/api/metrics")
					.header("X-Service-Token", "test-metrics-service-token-long-enough-for-test")
					.contentType(MediaType.APPLICATION_JSON)
					.content("[{\"source\":\"\",\"type\":\"counter\",\"level\":\"info\",\"message\":\"missing source\"}]"))
				.andExpect(status().isBadRequest());
	}

	@Test
	void rejectsRequestsWithoutTheServiceToken() throws Exception {
		mockMvc.perform(get("/api/metrics"))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(post("/api/metrics")
					.contentType(MediaType.APPLICATION_JSON)
					.content("[{\"source\":\"checkout\",\"type\":\"event\",\"level\":\"info\",\"message\":\"unauthorized\"}]"))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(get("/api/metrics")
					.header("X-Service-Token", "incorrect-shared-token-value-long-enough"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void healthCheckDoesNotRequireTheServiceToken() throws Exception {
		mockMvc.perform(get("/health"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("UP"));
	}
}
