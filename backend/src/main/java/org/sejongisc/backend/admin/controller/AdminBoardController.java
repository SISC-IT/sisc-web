package org.sejongisc.backend.admin.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.sejongisc.backend.admin.dto.ArchiveRestoreRequest;
import org.sejongisc.backend.admin.dto.ArchiveRestoreResponse;
import org.sejongisc.backend.admin.dto.ArchivedPostResponse;
import org.sejongisc.backend.admin.dto.BoardRenameRequest;
import org.sejongisc.backend.admin.service.AdminBoardService;
import org.sejongisc.backend.board.dto.BoardRequest;
import org.sejongisc.backend.common.auth.dto.CustomUserDetails;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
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
    description = "시스템 관리자용 게시판 생성, 수정, 삭제 및 아카이브 관리 API"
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
      summary = "게시판 삭제 및 아카이브 이관",
      description = "게시판과 하위 게시판을 삭제하고, 속한 게시물은 시스템 아카이브 게시판으로 이관합니다."
  )
  @DeleteMapping("/{boardId}")
  public ResponseEntity<String> deleteBoard(@PathVariable UUID boardId) {
    adminBoardService.deleteBoard(boardId);
    return ResponseEntity.ok("게시판 삭제 및 아카이브 이관이 완료되었습니다.");
  }

  @Operation(
      summary = "아카이브 게시물 목록 조회",
      description = "삭제된 게시판에서 아카이브로 이관된 게시물 목록을 페이징 조회합니다."
  )
  @GetMapping("/archive/posts")
  public ResponseEntity<Page<ArchivedPostResponse>> getArchivedPosts(
      @PageableDefault(size = 20, sort = "createdDate", direction = Sort.Direction.DESC)
      Pageable pageable) {
    return ResponseEntity.ok(adminBoardService.getArchivedPosts(pageable));
  }

  @Operation(
      summary = "아카이브 게시물 단건 복원",
      description = "원본과 동일한 이름의 재생성된 하위 게시판으로 아카이브 게시물을 복원합니다."
  )
  @PostMapping("/archive/posts/{postId}/restore")
  public ResponseEntity<Void> restoreArchivedPost(@PathVariable UUID postId) {
    adminBoardService.restoreArchivedPost(postId);
    return ResponseEntity.noContent().build();
  }

  @Operation(
      summary = "아카이브 게시물 게시판 일괄 복원",
      description = "지정한 하위 게시판과 원본 이름이 일치하는 아카이브 게시물을 일괄 복원합니다."
  )
  @PostMapping("/archive/restore")
  public ResponseEntity<ArchiveRestoreResponse> restoreArchivedPostsByBoard(
      @RequestBody @Valid ArchiveRestoreRequest request) {
    return ResponseEntity.ok(adminBoardService.restoreArchivedPostsByBoard(request.targetBoardId()));
  }

  @Operation(
      summary = "아카이브 게시물 영구 삭제",
      description = "아카이브에 보관된 게시물과 관련 첨부파일/댓글을 영구 삭제합니다."
  )
  @DeleteMapping("/archive/posts/{postId}")
  public ResponseEntity<Void> permanentlyDeleteArchivedPost(@PathVariable UUID postId) {
    adminBoardService.permanentlyDeleteArchivedPost(postId);
    return ResponseEntity.noContent().build();
  }
}
