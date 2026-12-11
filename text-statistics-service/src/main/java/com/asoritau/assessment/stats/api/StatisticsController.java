package com.asoritau.assessment.stats.api;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.asoritau.assessment.stats.model.RecordRequest;
import com.asoritau.assessment.stats.model.StatsResponse;
import com.asoritau.assessment.stats.service.StatisticsRegistry;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/stats")
public class StatisticsController {

    private final StatisticsRegistry registry;

    public StatisticsController(StatisticsRegistry registry) {
        this.registry = registry;
    }

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public StatsResponse getStats() {
        return StatsResponse.from(registry.snapshot());
    }

    /** Called by the processing service after each successfully analyzed text. */
    @PostMapping(path = "/records", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void record(@Valid @RequestBody RecordRequest request) {
        registry.record(request.wordCount());
    }
}
