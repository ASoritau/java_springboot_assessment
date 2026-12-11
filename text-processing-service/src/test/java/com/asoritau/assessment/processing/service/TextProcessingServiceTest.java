package com.asoritau.assessment.processing.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.asoritau.assessment.processing.client.AnalysisClient;
import com.asoritau.assessment.processing.client.StatsPublisher;
import com.asoritau.assessment.processing.model.AnalysisResult;

@ExtendWith(MockitoExtension.class)
class TextProcessingServiceTest {

    private static final long MAX_BYTES = 100;

    @Mock
    private AnalysisClient analysisClient;

    @Mock
    private StatsPublisher statsPublisher;

    private TextProcessingService service;

    @BeforeEach
    void setUp() {
        service = new TextProcessingService(analysisClient, statsPublisher, MAX_BYTES);
    }

    @Test
    void returnsTheAnalysisResultAndPublishesItsWordCount() {
        AnalysisResult analysis = resultWithWordCount(2);
        when(analysisClient.analyze("hello world")).thenReturn(analysis);

        AnalysisResult result = service.process(utf8("hello world"));

        assertThat(result).isSameAs(analysis);
        verify(statsPublisher).publish(2);
    }

    @Test
    void decodesMultiByteUtf8BeforeAnalysis() {
        when(analysisClient.analyze("café 你好")).thenReturn(resultWithWordCount(2));

        service.process(utf8("café 你好"));

        verify(analysisClient).analyze("café 你好");
    }

    @Test
    void stripsALeadingByteOrderMark() {
        byte[] withBom = concat(new byte[] {(byte) 0xEF, (byte) 0xBB, (byte) 0xBF}, utf8("hi"));
        when(analysisClient.analyze("hi")).thenReturn(resultWithWordCount(1));

        service.process(withBom);

        verify(analysisClient).analyze("hi");
    }

    @Test
    void acceptsContentExactlyAtTheSizeLimit() {
        String text = "a".repeat((int) MAX_BYTES);
        when(analysisClient.analyze(text)).thenReturn(resultWithWordCount(1));

        service.process(utf8(text));

        verify(analysisClient).analyze(text);
    }

    @Test
    void rejectsEmptyContentWithoutCallingAnyService() {
        assertThatThrownBy(() -> service.process(new byte[0]))
                .satisfies(e -> assertStatus(e, HttpStatus.BAD_REQUEST));

        verifyNoInteractions(analysisClient, statsPublisher);
    }

    @Test
    void rejectsWhitespaceOnlyContentWithoutCallingAnyService() {
        assertThatThrownBy(() -> service.process(utf8(" \n\t ")))
                .satisfies(e -> assertStatus(e, HttpStatus.BAD_REQUEST));

        verifyNoInteractions(analysisClient, statsPublisher);
    }

    @Test
    void rejectsContentOverTheSizeLimit() {
        byte[] tooLarge = utf8("a".repeat((int) MAX_BYTES + 1));

        assertThatThrownBy(() -> service.process(tooLarge))
                .satisfies(e -> assertStatus(e, HttpStatus.PAYLOAD_TOO_LARGE));

        verifyNoInteractions(analysisClient, statsPublisher);
    }

    @Test
    void rejectsBytesThatAreNotValidUtf8() {
        byte[] invalid = {(byte) 0xC3, (byte) 0x28};

        assertThatThrownBy(() -> service.process(invalid))
                .satisfies(e -> assertStatus(e, HttpStatus.UNPROCESSABLE_ENTITY));

        verifyNoInteractions(analysisClient, statsPublisher);
    }

    @Test
    void doesNotPublishStatisticsWhenTheAnalysisFails() {
        when(analysisClient.analyze("text")).thenThrow(
                new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Text analysis service is unavailable"));

        assertThatThrownBy(() -> service.process(utf8("text")))
                .satisfies(e -> assertStatus(e, HttpStatus.SERVICE_UNAVAILABLE));

        verifyNoInteractions(statsPublisher);
    }

    private static void assertStatus(Throwable thrown, HttpStatus expected) {
        assertThat(thrown).isInstanceOf(ResponseStatusException.class);
        assertThat(((ResponseStatusException) thrown).getStatusCode()).isEqualTo(expected);
    }

    private static AnalysisResult resultWithWordCount(int wordCount) {
        return new AnalysisResult(wordCount, 0, 0, List.of(), List.of());
    }

    private static byte[] utf8(String text) {
        return text.getBytes(StandardCharsets.UTF_8);
    }

    private static byte[] concat(byte[] first, byte[] second) {
        byte[] all = new byte[first.length + second.length];
        System.arraycopy(first, 0, all, 0, first.length);
        System.arraycopy(second, 0, all, first.length, second.length);
        return all;
    }
}
