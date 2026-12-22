package com.venu.Metricscollector.service;

import com.venu.Metricscollector.model.MetricLog;
import com.venu.Metricscollector.repository.MetricLogRepository;
import com.venu.Metricscollector.datadog.DatadogLogClient;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class MetricService {

    private final MetricLogRepository metricRepository;
    private final DatadogLogClient datadogLogClient;

    public MetricService(MetricLogRepository metricRepository, DatadogLogClient datadogLogClient) {
        this.metricRepository = metricRepository;
        this.datadogLogClient = datadogLogClient;
    }

    public List<MetricLog> saveAllMetrics(List<MetricLog> metrics) {
        List<MetricLog> savedMetrics = metricRepository.saveAll(metrics);
        datadogLogClient.publish(savedMetrics);
        return savedMetrics;
    }

    public List<MetricLog> getAllMetrics() {
        return metricRepository.findAll();
    }

    public List<MetricLog> getBySource(String source) {
        return metricRepository.findBySource(source);
    }

    public List<MetricLog> getByLevel(String level) {
        return metricRepository.findByLevel(level);
    }

    public List<MetricLog> getByMessage(String message) {
        return metricRepository.findByMessageContainingIgnoreCase(message);
    }

    public List<MetricLog> getByTimestamp(long timestamp) {
        return metricRepository.findByTimestamp(timestamp);
    }

    public List<MetricLog> getByTimestampRange(long start, long end) {
        return metricRepository.findByTimestampBetween(start, end);
    }

    public List<MetricLog> getByStartTimestamp(long start) {
        return metricRepository.findByTimestampGreaterThanEqual(start);
    }

    public List<MetricLog> getByEndTimestamp(long end) {
        return metricRepository.findByTimestampLessThanEqual(end);
    }

    public List<MetricLog> findByType(String type) {
        return metricRepository.findByType(type);
    }
}
