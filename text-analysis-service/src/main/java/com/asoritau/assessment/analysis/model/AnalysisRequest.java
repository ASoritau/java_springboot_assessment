package com.asoritau.assessment.analysis.model;

import jakarta.validation.constraints.NotBlank;

public record AnalysisRequest(@NotBlank String text) {
}
