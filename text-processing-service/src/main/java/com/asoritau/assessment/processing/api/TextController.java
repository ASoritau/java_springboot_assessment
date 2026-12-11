package com.asoritau.assessment.processing.api;

import java.io.IOException;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.asoritau.assessment.processing.model.AnalysisResult;
import com.asoritau.assessment.processing.service.TextProcessingService;

/** Public API. The same operation is offered for two input forms, selected by Content-Type. */
@RestController
@RequestMapping("/api/v1/text-analyses")
public class TextController {

    private final TextProcessingService service;

    public TextController(TextProcessingService service) {
        this.service = service;
    }

    /** Raw text in the request body: {@code Content-Type: text/plain}. */
    @PostMapping(consumes = MediaType.TEXT_PLAIN_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public AnalysisResult analyzeRawText(@RequestBody byte[] body) {
        return service.process(body);
    }

    /** Uploaded text file: {@code multipart/form-data} with the file in the {@code file} part. */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public AnalysisResult analyzeFile(@RequestPart("file") MultipartFile file) {
        try {
            return service.process(file.getBytes());
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unable to read the uploaded file", e);
        }
    }
}
