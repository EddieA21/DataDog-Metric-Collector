package com.venu.Metricscollector.controller;

import com.venu.Metricscollector.model.MetricLog;
import com.venu.Metricscollector.service.MetricService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/metrics")
public class MetricLogController {

    private static final Logger log = LoggerFactory.getLogger(MetricLogController.class);

    private final MetricService metricService;

    public MetricLogController(MetricService metricService) {
        this.metricService = metricService;
    }

    @PostMapping
    public ResponseEntity<List<MetricLog>> saveMetrics(@RequestBody @Valid @NotEmpty List<@Valid MetricLog> metrics) {
        long timestamp = System.currentTimeMillis();
        for (MetricLog metric : metrics) {
            metric.setTimestamp(timestamp);
        }
        List<MetricLog> savedMetrics = metricService.saveAllMetrics(metrics);
        log.info("Saved {} metric log record(s)", savedMetrics.size());
        return ResponseEntity.status(HttpStatus.CREATED).body(savedMetrics);
    }

    @GetMapping
    public ResponseEntity<List<MetricLog>> getAll() {
        return ResponseEntity.ok(metricService.getAllMetrics());
    }

    @GetMapping("/source/{source}")
    public ResponseEntity<List<MetricLog>> getBySource(@PathVariable String source) {
        return ResponseEntity.ok(metricService.getBySource(source));
    }

    @GetMapping("/type/{type}")
    public ResponseEntity<List<MetricLog>> getByType(@PathVariable String type) {
        return ResponseEntity.ok(metricService.findByType(type));
    }

    @GetMapping("/level/{level}")
    public ResponseEntity<List<MetricLog>> getByLevel(@PathVariable String level) {
        return ResponseEntity.ok(metricService.getByLevel(level));
    }

    @GetMapping("/by-timestamp")
    public ResponseEntity<List<MetricLog>> getMetricsByTimestampRange(
            @RequestParam(required = false) Long start,
            @RequestParam(required = false) Long end) {

        if (start != null && end != null && start > end) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "start must be less than or equal to end");
        }

        List<MetricLog> results;

        if (start != null && end != null) {
            results = metricService.getByTimestampRange(start, end);
        } else if (start != null) {
            results = metricService.getByStartTimestamp(start);
        } else if (end != null) {
            results = metricService.getByEndTimestamp(end);
        } else {
            results = metricService.getAllMetrics();
        }

        return ResponseEntity.ok(results);
    }
}
