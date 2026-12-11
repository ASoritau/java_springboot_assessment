package com.asoritau.assessment.processing.model;

/** Request contract of the analysis service. Duplicated on purpose: services share contracts, not code. */
public record AnalysisRequest(String text) {
}
