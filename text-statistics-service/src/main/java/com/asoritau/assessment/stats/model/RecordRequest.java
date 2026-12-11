package com.asoritau.assessment.stats.model;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Boxed so a missing field is rejected instead of silently defaulting to 0. */
public record RecordRequest(@NotNull @Min(0) Integer wordCount) {
}
