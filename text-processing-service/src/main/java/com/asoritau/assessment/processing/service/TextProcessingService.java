package com.asoritau.assessment.processing.service;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.asoritau.assessment.processing.client.AnalysisClient;
import com.asoritau.assessment.processing.client.StatsPublisher;
import com.asoritau.assessment.processing.model.AnalysisResult;

/**
 * Validates and decodes incoming text (raw body or file content), has it analyzed, then reports
 * the word count to the statistics service. Input is always interpreted as UTF-8.
 */
@Service
public class TextProcessingService {

    private static final char BYTE_ORDER_MARK = '﻿';

    private final AnalysisClient analysisClient;
    private final StatsPublisher statsPublisher;
    private final long maxBytes;

    public TextProcessingService(
            AnalysisClient analysisClient,
            StatsPublisher statsPublisher,
            @Value("${text-processing.max-bytes:2097152}") long maxBytes) {
        this.analysisClient = analysisClient;
        this.statsPublisher = statsPublisher;
        this.maxBytes = maxBytes;
    }

    public AnalysisResult process(byte[] content) {
        if (content.length > maxBytes) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE,
                    "Text exceeds the maximum allowed size of " + maxBytes + " bytes");
        }
        String text = decode(content);
        if (text.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Text must not be empty");
        }

        AnalysisResult result = analysisClient.analyze(text);
        statsPublisher.publish(result.wordCount());
        return result;
    }

    private static String decode(byte[] content) {
        try {
            String text = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(content))
                    .toString();
            return !text.isEmpty() && text.charAt(0) == BYTE_ORDER_MARK ? text.substring(1) : text;
        } catch (CharacterCodingException e) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "Content is not valid UTF-8 text");
        }
    }
}
