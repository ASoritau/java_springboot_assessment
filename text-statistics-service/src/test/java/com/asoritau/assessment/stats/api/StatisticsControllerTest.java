package com.asoritau.assessment.stats.api;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.asoritau.assessment.stats.model.StatsSnapshot;
import com.asoritau.assessment.stats.service.StatisticsRegistry;

@WebMvcTest(StatisticsController.class)
class StatisticsControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private StatisticsRegistry registry;

    @Test
    void getReturnsTotalsAndBothAverages() throws Exception {
        when(registry.snapshot()).thenReturn(new StatsSnapshot(30, 3, 20, 2));

        mockMvc.perform(get("/api/v1/stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalWordsProcessed").value(30))
                .andExpect(jsonPath("$.totalTextsProcessed").value(3))
                .andExpect(jsonPath("$.averageWordsPerText").value(10.0))
                .andExpect(jsonPath("$.averageWordsPerTextLast60Seconds").value(10.0))
                .andExpect(jsonPath("$.textsProcessedLast60Seconds").value(2));
    }

    @Test
    void getReturnsZerosWhenNothingWasProcessed() throws Exception {
        when(registry.snapshot()).thenReturn(new StatsSnapshot(0, 0, 0, 0));

        mockMvc.perform(get("/api/v1/stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalWordsProcessed").value(0))
                .andExpect(jsonPath("$.averageWordsPerText").value(0.0))
                .andExpect(jsonPath("$.averageWordsPerTextLast60Seconds").value(0.0));
    }

    @Test
    void postRecordStoresTheWordCountAndReturnsNoContent() throws Exception {
        mockMvc.perform(post("/api/v1/stats/records")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"wordCount\":7}"))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(registry).record(7);
    }

    @Test
    void postRecordAcceptsZeroWords() throws Exception {
        mockMvc.perform(post("/api/v1/stats/records")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"wordCount\":0}"))
                .andExpect(status().isNoContent());

        verify(registry).record(0);
    }

    @Test
    void postRecordRejectsNegativeWordCount() throws Exception {
        mockMvc.perform(post("/api/v1/stats/records")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"wordCount\":-1}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(registry);
    }

    @Test
    void postRecordRejectsMissingWordCountInsteadOfRecordingZero() throws Exception {
        mockMvc.perform(post("/api/v1/stats/records")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(registry);
    }

    @Test
    void postRecordRejectsNonNumericWordCount() throws Exception {
        mockMvc.perform(post("/api/v1/stats/records")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"wordCount\":\"many\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(registry);
    }

    @Test
    void postRecordRejectsNonJsonContentType() throws Exception {
        mockMvc.perform(post("/api/v1/stats/records")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("7"))
                .andExpect(status().isUnsupportedMediaType());

        verifyNoInteractions(registry);
    }
}
