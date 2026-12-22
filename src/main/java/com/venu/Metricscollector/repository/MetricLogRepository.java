package com.venu.Metricscollector.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.venu.Metricscollector.model.MetricLog;

import java.util.List;

public interface MetricLogRepository extends JpaRepository<MetricLog, Long> {
    List<MetricLog> findBySource(String source);
    List<MetricLog> findByLevel(String level);
    List<MetricLog> findByMessageContainingIgnoreCase(String message);
    List<MetricLog> findByType(String type);
    List<MetricLog> findByTimestamp(long timestamp);
    List<MetricLog> findByTimestampBetween(long start, long end);
    List<MetricLog> findByTimestampGreaterThanEqual(long start);
    List<MetricLog> findByTimestampLessThanEqual(long end);
}
