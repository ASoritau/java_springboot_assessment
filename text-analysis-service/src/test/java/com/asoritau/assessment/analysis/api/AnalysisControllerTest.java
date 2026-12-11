package com.asoritau.assessment.analysis.api;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.asoritau.assessment.analysis.model.AnalysisResult;
import com.asoritau.assessment.analysis.model.WordFrequency;
import com.asoritau.assessment.analysis.service.TextAnalyzer;

@WebMvcTest(AnalysisController.class)
class AnalysisControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private TextAnalyzer analyzer;

    @Test
    void returnsTheAnalysisAsJson() throws Exception {
        when(analyzer.analyze("hello world. hello")).thenReturn(new AnalysisResult(
                3, 18, 18, List.of(new WordFrequency("hello", 2), new WordFrequency("world", 1)),
                List.of("hello world", "hello")));

        mockMvc.perform(post("/api/v1/analyses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"hello world. hello\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.wordCount").value(3))
                .andExpect(jsonPath("$.characterCount").value(18))
                .andExpect(jsonPath("$.byteCount").value(18))
                .andExpect(jsonPath("$.topWords[0].word").value("hello"))
                .andExpect(jsonPath("$.topWords[0].count").value(2))
                .andExpect(jsonPath("$.sentences[1]").value("hello"));
    }

    @Test
    void rejectsBlankTextWithoutCallingTheAnalyzer() throws Exception {
        mockMvc.perform(post("/api/v1/analyses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"   \"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(analyzer);
    }

    @Test
    void rejectsMissingTextField() throws Exception {
        mockMvc.perform(post("/api/v1/analyses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(analyzer);
    }

    @Test
    void rejectsMalformedJson() throws Exception {
        mockMvc.perform(post("/api/v1/analyses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{not json"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsNonJsonContentType() throws Exception {
        mockMvc.perform(post("/api/v1/analyses")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("hello"))
                .andExpect(status().isUnsupportedMediaType());

        verifyNoInteractions(analyzer);
    }

    @Test
    void passesTheTextThroughUnchanged() throws Exception {
        when(analyzer.analyze("  keep   spacing ")).thenReturn(
                new AnalysisResult(2, 17, 17, List.of(), List.of()));

        mockMvc.perform(post("/api/v1/analyses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"  keep   spacing \"}"))
                .andExpect(status().isOk());

        verify(analyzer).analyze("  keep   spacing ");
    }
}
