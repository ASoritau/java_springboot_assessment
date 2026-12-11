package com.asoritau.assessment.processing.api;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

class UploadExceptionHandlerTest {

    @Test
    void anOversizedUploadBecomesA413Problem() {
        ProblemDetail problem = new UploadExceptionHandler()
                .handleTooLarge(new MaxUploadSizeExceededException(2_097_152));

        assertThat(problem.getStatus()).isEqualTo(HttpStatus.PAYLOAD_TOO_LARGE.value());
        assertThat(problem.getDetail()).contains("maximum allowed size");
    }
}
