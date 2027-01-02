package org.sejongisc.backend.admin.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.sejongisc.backend.admin.dto.BoardRenameRequest;
import org.sejongisc.backend.admin.service.AdminBoardService;
import org.sejongisc.backend.board.dto.BoardRequest;
import org.sejongisc.backend.common.auth.dto.CustomUserDetails;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@PreAuthorize("hasRole('SYSTEM_ADMIN')")
@RequestMapping("/api/admin/board")
@Tag(
    name = "00. 관리자 게시판 관리 API",
    description = "시스템 관리자용 게시판 생성, 수정 및 삭제 API"
)
public class AdminBoardController {

  private final AdminBoardService adminBoardService;

  @Operation(
      summary = "게시판 생성",
      description = "게시판 이름과 상위 게시판 ID로 새 게시판을 생성합니다. 상위 게시판 ID가 null이면 최상위 게시판으로 생성됩니다."
  )
  @PostMapping
  public ResponseEntity<Void> createBoard(
      @RequestBody @Valid BoardRequest request,
      @AuthenticationPrincipal CustomUserDetails customUserDetails) {
    UUID userId = customUserDetails.getUserId();
    adminBoardService.createBoard(request, userId);
    return ResponseEntity.ok().build();
  }

  @Operation(
      summary = "게시판 이름 변경",
      description = "시스템 관리자가 보호되지 않은 게시판의 이름을 변경합니다."
  )
  @PatchMapping("/{boardId}")
  public ResponseEntity<Void> renameBoard(
      @PathVariable UUID boardId,
      @RequestBody @Valid BoardRenameRequest request) {
    adminBoardService.renameBoard(boardId, request);
    return ResponseEntity.noContent().build();
  }

  @Operation(
      summary = "게시판 삭제",
      description = "게시판과 하위 게시판 및 소속 게시물을 영구 삭제합니다."
  )
  @DeleteMapping("/{boardId}")
  public ResponseEntity<String> deleteBoard(@PathVariable UUID boardId) {
    adminBoardService.deleteBoard(boardId);
    return ResponseEntity.ok("게시판 삭제가 완료되었습니다.");
  }
}
