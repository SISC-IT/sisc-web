package org.sejongisc.backend.competition.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.sejongisc.backend.competition.dto.CompetitionHoldingResponse;
import org.sejongisc.backend.competition.dto.CompetitionSummaryResponse;
import org.sejongisc.backend.competition.service.CompetitionPortfolioService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/competitions/{competitionId}/participants/{participantId}")
@Tag(name = "수익률 대결 참가자 포트폴리오 API", description = "결과 공개 후 다른 참가자의 보유 종목·날짜별 현황 조회 API")
public class CompetitionParticipantPortfolioController {

    private final CompetitionPortfolioService portfolioService;

    @Operation(
            summary = "참가자 보유 종목 조회",
            description = """
            순위의 participantId로 그 참가자의 보유 종목을 반환합니다. 응답 형식은 내 보유 종목 조회와 같습니다. \s
            - 결과 공개(FINALIZED) 전에는 403 COMPETITION_RESULT_NOT_PUBLIC입니다. \s
            - 다른 대회의 참가자이거나 제외된 참가자이면 404 COMPETITION_PARTICIPANT_NOT_FOUND입니다. \s
            - 이름과 userId는 반환하지 않습니다.
            """
    )
    @GetMapping("/holdings")
    public ResponseEntity<List<CompetitionHoldingResponse>> getHoldings(
            @PathVariable UUID competitionId,
            @PathVariable UUID participantId
    ) {
        return ResponseEntity.ok(portfolioService.getParticipantHoldings(competitionId, participantId));
    }

    @Operation(
            summary = "참가자 날짜별 현황 조회",
            description = """
            순위의 participantId로 그 참가자의 그날 자산·수익률을 반환합니다. 응답 형식은 내 날짜별 현황 조회와 같습니다. \s
            - date를 생략하면 종료일입니다. 종료일 값은 최종 순위와 같은 16:00 스냅샷 기준입니다. \s
            - 대회 기간(시작일~종료일) 밖 날짜는 400 INVALID_INPUT_VALUE입니다. \s
            - 결과 공개(FINALIZED) 전에는 403 COMPETITION_RESULT_NOT_PUBLIC입니다. \s
            - 다른 대회의 참가자이거나 제외된 참가자이면 404 COMPETITION_PARTICIPANT_NOT_FOUND입니다.
            """
    )
    @GetMapping("/summary")
    public ResponseEntity<CompetitionSummaryResponse> getSummary(
            @PathVariable UUID competitionId,
            @PathVariable UUID participantId,
            @RequestParam(required = false) LocalDate date
    ) {
        return ResponseEntity.ok(portfolioService.getParticipantSummary(competitionId, participantId, date));
    }
}
