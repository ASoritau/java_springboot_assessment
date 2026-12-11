package com.asoritau.assessment.processing.api;

import static org.mockito.AdditionalMatchers.aryEq;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import com.asoritau.assessment.processing.model.AnalysisResult;
import com.asoritau.assessment.processing.model.WordFrequency;
import com.asoritau.assessment.processing.service.TextProcessingService;

/** Tests the HTTP contract only; the processing service (and so both downstream services) is mocked. */
@WebMvcTest(TextController.class)
class TextControllerTest {

    private static final String URL = "/api/v1/text-analyses";

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private TextProcessingService service;

    @Test
    void rawTextIsPassedAsBytesAndTheAnalysisIsReturnedAsJson() throws Exception {
        byte[] body = "Hello world. Hello".getBytes(StandardCharsets.UTF_8);
        when(service.process(aryEq(body))).thenReturn(sampleResult());

        mockMvc.perform(post(URL).contentType(MediaType.TEXT_PLAIN).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.wordCount").value(3))
                .andExpect(jsonPath("$.characterCount").value(18))
                .andExpect(jsonPath("$.byteCount").value(18))
                .andExpect(jsonPath("$.topWords[0].word").value("hello"))
                .andExpect(jsonPath("$.topWords[0].count").value(2))
                .andExpect(jsonPath("$.sentences[0]").value("Hello world"));

        verify(service).process(aryEq(body));
    }

    @Test
    void anUploadedFileIsPassedAsBytesAndTheAnalysisIsReturnedAsJson() throws Exception {
        byte[] content = "Hello world. Hello".getBytes(StandardCharsets.UTF_8);
        when(service.process(aryEq(content))).thenReturn(sampleResult());

        mockMvc.perform(multipart(URL).file(new MockMultipartFile("file", "sample.txt", "text/plain", content)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.wordCount").value(3))
                .andExpect(jsonPath("$.sentences[1]").value("Hello"));

        verify(service).process(aryEq(content));
    }

    @Test
    void aMultipartRequestWithoutTheFilePartIsABadRequest() throws Exception {
        mockMvc.perform(multipart(URL).file(new MockMultipartFile("other", "x.txt", "text/plain", "x".getBytes())))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @Test
    void anUnsupportedContentTypeIsRejected() throws Exception {
        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnsupportedMediaType());

        verifyNoInteractions(service);
    }

    @Test
    void aServiceFailureIsRenderedAsAProblemWithTheSameStatus() throws Exception {
        when(service.process(any())).thenThrow(
                new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Text analysis service is unavailable"));

        mockMvc.perform(post(URL).contentType(MediaType.TEXT_PLAIN).content("text"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.detail").value("Text analysis service is unavailable"));
    }

    @Test
    void validationFailuresFromTheServiceKeepTheirStatus() throws Exception {
        when(service.process(any())).thenThrow(new ResponseStatusException(HttpStatus.BAD_REQUEST, "Text must not be empty"));

        mockMvc.perform(post(URL).contentType(MediaType.TEXT_PLAIN).content(" "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Text must not be empty"));
    }

    private static AnalysisResult sampleResult() {
        return new AnalysisResult(3, 18, 18,
                List.of(new WordFrequency("hello", 2), new WordFrequency("world", 1)),
                List.of("Hello world", "Hello"));
    }
}
