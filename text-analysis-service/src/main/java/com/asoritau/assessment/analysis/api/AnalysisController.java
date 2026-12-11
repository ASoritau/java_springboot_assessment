package com.asoritau.assessment.analysis.api;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.asoritau.assessment.analysis.model.AnalysisRequest;
import com.asoritau.assessment.analysis.model.AnalysisResult;
import com.asoritau.assessment.analysis.service.TextAnalyzer;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/analyses")
public class AnalysisController {

    private final TextAnalyzer analyzer;

    public AnalysisController(TextAnalyzer analyzer) {
        this.analyzer = analyzer;
    }

    /** Analyzes the given text. Nothing is stored, so this is a computation, not a resource creation: 200 OK. */
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public AnalysisResult analyze(@Valid @RequestBody AnalysisRequest request) {
        return analyzer.analyze(request.text());
    }
}
