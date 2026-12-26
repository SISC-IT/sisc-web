package org.sejongisc.backend.competition.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.sejongisc.backend.common.exception.CustomException;
import org.sejongisc.backend.common.exception.ErrorCode;
import org.sejongisc.backend.common.exception.controller.GlobalExceptionHandler;
import org.sejongisc.backend.competition.dto.CompetitionHoldingResponse;
import org.sejongisc.backend.competition.service.CompetitionPortfolioService;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class CompetitionParticipantPortfolioControllerTest {

    @Mock
    private CompetitionPortfolioService portfolioService;

    @InjectMocks
    private CompetitionParticipantPortfolioController controller;

    private MockMvc mockMvc;
    private final UUID competitionId = UUID.randomUUID();
    private final UUID participantId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("GET /participants/{participantId}/holdings - 그 참가자의 보유 종목을 반환한다")
    void getHoldings() throws Exception {
        when(portfolioService.getParticipantHoldings(competitionId, participantId)).thenReturn(List.of(
                new CompetitionHoldingResponse("005930", "삼성전자", 10L, new BigDecimal("60000"),
                        new BigDecimal("63000"), LocalDate.of(2026, 11, 20),
                        new BigDecimal("630000"), new BigDecimal("30000"), new BigDecimal("0.050000"))));

        mockMvc.perform(get("/api/competitions/{competitionId}/participants/{participantId}/holdings",
                        competitionId, participantId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].ticker").value("005930"))
                .andExpect(jsonPath("$[0].evaluationAmount").value(630000));
    }

    @Test
    @DisplayName("GET /participants/{participantId}/summary - 결과 공개 전이면 403")
    void getSummaryBeforeFinalized() throws Exception {
        when(portfolioService.getParticipantSummary(competitionId, participantId, LocalDate.of(2026, 11, 20)))
                .thenThrow(new CustomException(ErrorCode.COMPETITION_RESULT_NOT_PUBLIC));

        mockMvc.perform(get("/api/competitions/{competitionId}/participants/{participantId}/summary",
                        competitionId, participantId)
                        .param("date", "2026-11-20"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("COMPETITION_RESULT_NOT_PUBLIC"));
    }
}
