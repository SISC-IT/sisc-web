package org.sejongisc.backend.admin.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.sejongisc.backend.admin.dto.ArchiveRestoreResponse;
import org.sejongisc.backend.admin.dto.ArchivedPostResponse;
import org.sejongisc.backend.admin.dto.BoardRenameRequest;
import org.sejongisc.backend.board.dto.BoardRequest;
import org.sejongisc.backend.board.entity.Board;
import org.sejongisc.backend.board.entity.BoardType;
import org.sejongisc.backend.board.entity.Post;
import org.sejongisc.backend.board.repository.BoardRepository;
import org.sejongisc.backend.board.repository.PostRepository;
import org.sejongisc.backend.board.service.PostService;
import org.sejongisc.backend.common.exception.CustomException;
import org.sejongisc.backend.common.exception.ErrorCode;
import org.sejongisc.backend.user.entity.Role;
import org.sejongisc.backend.user.entity.User;
import org.sejongisc.backend.user.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

@ExtendWith(MockitoExtension.class)
class AdminBoardServiceTest {

  @InjectMocks
  private AdminBoardService adminBoardService;

  @Mock
  private UserRepository userRepository;
  @Mock
  private PostRepository postRepository;
  @Mock
  private BoardRepository boardRepository;
  @Mock
  private PostService postService;

  private UUID userId;
  private User adminUser;
  private Board archiveBoard;

  @BeforeEach
  void setUp() {
    userId = UUID.randomUUID();
    adminUser = User.builder()
        .userId(userId)
        .name("Admin")
        .email("admin@example.com")
        .role(Role.SYSTEM_ADMIN)
        .build();
    archiveBoard = Board.builder()
        .boardId(UUID.randomUUID())
        .boardName("아카이브")
        .boardType(BoardType.ARCHIVE)
        .build();
  }

  @Test
  @DisplayName("게시판 생성 - 최상위 및 하위 게시판 성공 (이름 trim 및 NORMAL 타입 설정)")
  void createBoard_topLevelAndSubBoard_success() {
    Board parent = board(UUID.randomUUID(), "커뮤니티", null, BoardType.NORMAL);
    when(userRepository.findById(userId)).thenReturn(Optional.of(adminUser));
    when(boardRepository.findById(parent.getBoardId())).thenReturn(Optional.of(parent));

    adminBoardService.createBoard(BoardRequest.builder().boardName("  리서치  ").build(), userId);
    adminBoardService.createBoard(
        BoardRequest.builder().boardName("  자유  ").parentBoardId(parent.getBoardId()).build(),
        userId
    );

    ArgumentCaptor<Board> captor = ArgumentCaptor.forClass(Board.class);
    verify(boardRepository, org.mockito.Mockito.times(2)).save(captor.capture());

    List<Board> saved = captor.getAllValues();
    assertThat(saved.get(0).getBoardName()).isEqualTo("리서치");
    assertThat(saved.get(0).getParentBoard()).isNull();
    assertThat(saved.get(0).getBoardType()).isEqualTo(BoardType.NORMAL);

    assertThat(saved.get(1).getBoardName()).isEqualTo("자유");
    assertThat(saved.get(1).getParentBoard()).isSameAs(parent);
    assertThat(saved.get(1).getBoardType()).isEqualTo(BoardType.NORMAL);
  }

  @ParameterizedTest
  @NullSource
  @ValueSource(strings = {"", "   ", "게시판", "  게시판  "})
  @DisplayName("게시판 생성 - null/공백/정규화 빈 이름은 INVALID_INPUT_VALUE")
  void createBoard_blankName_throwsInvalidInput(String name) {
    when(userRepository.findById(userId)).thenReturn(Optional.of(adminUser));

    CustomException ex = assertThrows(CustomException.class,
        () -> adminBoardService.createBoard(BoardRequest.builder().boardName(name).build(), userId));
    assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.INVALID_INPUT_VALUE);
  }

  @Test
  @DisplayName("게시판 생성 - 50자 초과 이름은 INVALID_INPUT_VALUE")
  void createBoard_tooLongName_throwsInvalidInput() {
    when(userRepository.findById(userId)).thenReturn(Optional.of(adminUser));

    CustomException ex = assertThrows(CustomException.class,
        () -> adminBoardService.createBoard(
            BoardRequest.builder().boardName("a".repeat(51)).build(), userId));
    assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.INVALID_INPUT_VALUE);
  }

  @ParameterizedTest
  @CsvSource({
      "disclosure, RESERVED_BOARD_NAME",
      "disclosures, RESERVED_BOARD_NAME",
      "write, RESERVED_BOARD_NAME",
      "root, RESERVED_BOARD_NAME",
      "아카이브, RESERVED_BOARD_NAME",
      "아카이브 게시판, RESERVED_BOARD_NAME",
      "전체, PROTECTED_BOARD",
      "전체 게시판, PROTECTED_BOARD"
  })
  @DisplayName("게시판 생성 - 예약어 및 최상위 '전체' 이름 거부")
  void createBoard_reservedOrAllName_throws(String name, ErrorCode expected) {
    when(userRepository.findById(userId)).thenReturn(Optional.of(adminUser));

    CustomException ex = assertThrows(CustomException.class,
        () -> adminBoardService.createBoard(BoardRequest.builder().boardName(name).build(), userId));
    assertThat(ex.getErrorCode()).isEqualTo(expected);
  }

  @Test
  @DisplayName("게시판 생성 - 아카이브 하위 생성 거부 (PROTECTED_BOARD)")
  void createBoard_archiveParent_throwsProtectedBoard() {
    when(userRepository.findById(userId)).thenReturn(Optional.of(adminUser));
    when(boardRepository.findById(archiveBoard.getBoardId())).thenReturn(Optional.of(archiveBoard));

    CustomException ex = assertThrows(CustomException.class,
        () -> adminBoardService.createBoard(
            BoardRequest.builder().boardName("자유").parentBoardId(archiveBoard.getBoardId()).build(),
            userId));
    assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.PROTECTED_BOARD);
  }

  @Test
  @DisplayName("게시판 생성 - 3단계(손자) 게시판 생성 거부 (INVALID_BOARD_TYPE)")
  void createBoard_grandchildBoard_throwsInvalidBoardType() {
    Board root = board(UUID.randomUUID(), "커뮤니티", null, BoardType.NORMAL);
    Board child = board(UUID.randomUUID(), "자유", root, BoardType.NORMAL);
    when(userRepository.findById(userId)).thenReturn(Optional.of(adminUser));
    when(boardRepository.findById(child.getBoardId())).thenReturn(Optional.of(child));

    CustomException ex = assertThrows(CustomException.class,
        () -> adminBoardService.createBoard(
            BoardRequest.builder().boardName("손자").parentBoardId(child.getBoardId()).build(),
            userId));
    assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.INVALID_BOARD_TYPE);
    verify(boardRepository, never()).save(any(Board.class));
  }

  @Test
  @DisplayName("게시판 생성 - 동일 상위 내 중복 이름 거부 (최상위 정규화 비교 포함)")
  void createBoard_duplicateSibling_throwsDuplicateBoardName() {
    UUID parentId = UUID.randomUUID();
    Board parent = board(parentId, "커뮤니티", null, BoardType.NORMAL);
    Board research = board(UUID.randomUUID(), "리서치", null, BoardType.NORMAL);
    when(userRepository.findById(userId)).thenReturn(Optional.of(adminUser));
    when(boardRepository.findAllByParentBoardIsNullAndBoardType(BoardType.NORMAL))
        .thenReturn(List.of(parent, research));
    when(boardRepository.findById(parentId)).thenReturn(Optional.of(parent));
    when(boardRepository.existsByParentBoard_BoardIdAndBoardTypeAndBoardNameIgnoreCase(
        parentId, BoardType.NORMAL, "자유")).thenReturn(true);

    CustomException topEx = assertThrows(CustomException.class,
        () -> adminBoardService.createBoard(BoardRequest.builder().boardName("커뮤니티").build(), userId));
    CustomException normalizedEx = assertThrows(CustomException.class,
        () -> adminBoardService.createBoard(BoardRequest.builder().boardName("리서치  게시판").build(), userId));
    CustomException subEx = assertThrows(CustomException.class,
        () -> adminBoardService.createBoard(
            BoardRequest.builder().boardName("자유").parentBoardId(parentId).build(), userId));

    assertThat(topEx.getErrorCode()).isEqualTo(ErrorCode.DUPLICATE_BOARD_NAME);
    assertThat(normalizedEx.getErrorCode()).isEqualTo(ErrorCode.DUPLICATE_BOARD_NAME);
    assertThat(subEx.getErrorCode()).isEqualTo(ErrorCode.DUPLICATE_BOARD_NAME);
  }

  @Test
  @DisplayName("게시판 이름 변경 - 성공 (잠금 후 trim 반영)")
  void renameBoard_success() {
    Board parent = board(UUID.randomUUID(), "커뮤니티", null, BoardType.NORMAL);
    Board target = board(UUID.randomUUID(), "구이름", parent, BoardType.NORMAL);
    when(boardRepository.findByIdForUpdate(target.getBoardId())).thenReturn(Optional.of(target));

    adminBoardService.renameBoard(target.getBoardId(), new BoardRenameRequest("  새이름  "));

    assertThat(target.getBoardName()).isEqualTo("새이름");
  }

  @ParameterizedTest
  @CsvSource({
      "ARCHIVE, 아카이브",
      "NORMAL, 전체",
      "NORMAL, 전체 게시판"
  })
  @DisplayName("게시판 이름 변경 - 보호 게시판 거부 (PROTECTED_BOARD)")
  void renameBoard_protectedBoard_throws(BoardType type, String name) {
    Board target = board(UUID.randomUUID(), name, null, type);
    when(boardRepository.findByIdForUpdate(target.getBoardId())).thenReturn(Optional.of(target));

    CustomException ex = assertThrows(CustomException.class,
        () -> adminBoardService.renameBoard(target.getBoardId(), new BoardRenameRequest("변경")));
    assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.PROTECTED_BOARD);
  }

  @Test
  @DisplayName("게시판 이름 변경 - 최상위 '전체' 변경/예약어/중복 거부")
  void renameBoard_invalidTargets_throw() {
    Board topLevel = board(UUID.randomUUID(), "커뮤니티", null, BoardType.NORMAL);
    when(boardRepository.findByIdForUpdate(topLevel.getBoardId())).thenReturn(Optional.of(topLevel));

    CustomException allEx = assertThrows(CustomException.class,
        () -> adminBoardService.renameBoard(topLevel.getBoardId(), new BoardRenameRequest("전체 게시판")));
    assertThat(allEx.getErrorCode()).isEqualTo(ErrorCode.PROTECTED_BOARD);

    CustomException reservedEx = assertThrows(CustomException.class,
        () -> adminBoardService.renameBoard(topLevel.getBoardId(), new BoardRenameRequest("write")));
    assertThat(reservedEx.getErrorCode()).isEqualTo(ErrorCode.RESERVED_BOARD_NAME);

    Board research = board(UUID.randomUUID(), "리서치", null, BoardType.NORMAL);
    when(boardRepository.findAllByParentBoardIsNullAndBoardType(BoardType.NORMAL))
        .thenReturn(List.of(topLevel, research));
    CustomException dupEx = assertThrows(CustomException.class,
        () -> adminBoardService.renameBoard(topLevel.getBoardId(), new BoardRenameRequest("리서치 게시판")));
    assertThat(dupEx.getErrorCode()).isEqualTo(ErrorCode.DUPLICATE_BOARD_NAME);
  }

  @Test
  @DisplayName("게시판 삭제 - 게시글 아카이브 이관 후 자식 -> flush -> 부모 순 삭제")
  void deleteBoard_movesPostsAndDeletesChildrenBeforeTarget() {
    UUID targetId = UUID.randomUUID();
    UUID childId = UUID.randomUUID();
    Board target = board(targetId, "커뮤니티", null, BoardType.NORMAL);
    Board child = board(childId, "자유", target, BoardType.NORMAL);

    when(boardRepository.findByIdForUpdate(targetId)).thenReturn(Optional.of(target));
    when(boardRepository.findByBoardType(BoardType.ARCHIVE)).thenReturn(Optional.empty());
    when(boardRepository.saveAndFlush(any(Board.class))).thenReturn(archiveBoard);
    when(boardRepository.findAllByParentBoardIdForUpdate(targetId)).thenReturn(List.of(child));

    adminBoardService.deleteBoard(targetId);

    InOrder order = inOrder(postRepository, boardRepository);
    order.verify(postRepository).movePostsToArchive(
        childId, archiveBoard, targetId, "커뮤니티", "자유");
    order.verify(postRepository).movePostsToArchive(
        targetId, archiveBoard, null, null, "커뮤니티");
    order.verify(boardRepository).deleteById(childId);
    order.verify(boardRepository).flush();
    order.verify(boardRepository).deleteById(targetId);
  }

  @ParameterizedTest
  @CsvSource({
      "ARCHIVE, 아카이브",
      "NORMAL, 전체"
  })
  @DisplayName("게시판 삭제 - 보호 게시판 거부 (PROTECTED_BOARD)")
  void deleteBoard_protectedBoard_throws(BoardType type, String name) {
    Board target = board(UUID.randomUUID(), name, null, type);
    when(boardRepository.findByIdForUpdate(target.getBoardId())).thenReturn(Optional.of(target));

    CustomException ex = assertThrows(CustomException.class,
        () -> adminBoardService.deleteBoard(target.getBoardId()));
    assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.PROTECTED_BOARD);
    verify(boardRepository, never()).deleteById(any());
  }

  @Test
  @DisplayName("아카이브 게시물 조회 - 익명 마스킹 및 매핑 확인")
  void getArchivedPosts_mapsPostsIncludingAnonymousMasking() {
    Pageable pageable = PageRequest.of(0, 20);
    Post normalPost = Post.builder()
        .postId(UUID.randomUUID())
        .user(adminUser)
        .board(archiveBoard)
        .title("일반글")
        .content("내용")
        .anonymous(false)
        .archivedFromParentBoardId(UUID.randomUUID())
        .archivedFromParentBoardName("커뮤니티")
        .archivedFromBoardName("자유")
        .build();
    Post anonPost = Post.builder()
        .postId(UUID.randomUUID())
        .user(adminUser)
        .board(archiveBoard)
        .title("익명글")
        .content("내용")
        .anonymous(true)
        .archivedFromParentBoardName("커뮤니티")
        .archivedFromBoardName("비밀")
        .build();

    when(boardRepository.findByBoardType(BoardType.ARCHIVE)).thenReturn(Optional.of(archiveBoard));
    when(postRepository.findAllByBoard(archiveBoard, pageable))
        .thenReturn(new PageImpl<>(List.of(normalPost, anonPost), pageable, 2));

    Page<ArchivedPostResponse> result = adminBoardService.getArchivedPosts(pageable);

    assertThat(result.getTotalElements()).isEqualTo(2);
    assertThat(result.getContent().get(0).authorName()).isEqualTo("Admin");
    assertThat(result.getContent().get(0).archivedFromBoardName()).isEqualTo("자유");
    assertThat(result.getContent().get(1).authorName()).isEqualTo("익명");
    assertThat(result.getContent().get(1).anonymous()).isTrue();
  }

  @Test
  @DisplayName("아카이브 게시물 조회 - 아카이브 게시판 없으면 빈 페이지 반환")
  void getArchivedPosts_noArchiveBoard_returnsEmptyPage() {
    Pageable pageable = PageRequest.of(0, 20);
    when(boardRepository.findByBoardType(BoardType.ARCHIVE)).thenReturn(Optional.empty());

    Page<ArchivedPostResponse> result = adminBoardService.getArchivedPosts(pageable);
    assertThat(result).isEmpty();
  }

  @Test
  @DisplayName("아카이브 단건 복원 - 1순위(부모 ID+하위 이름) 매칭 성공 (부모 이름 변경 후에도 복원)")
  void restoreArchivedPost_priority1ByParentBoardId_restoresEvenWhenParentRenamed() {
    UUID originalParentId = UUID.randomUUID();
    Board renamedParent = board(originalParentId, "변경된커뮤니티", null, BoardType.NORMAL);
    Board targetChild = board(UUID.randomUUID(), "자유", renamedParent, BoardType.NORMAL);
    Post post = Post.builder()
        .postId(UUID.randomUUID())
        .board(archiveBoard)
        .archivedFromParentBoardId(originalParentId)
        .archivedFromParentBoardName("기존커뮤니티")
        .archivedFromBoardName("자유")
        .build();

    when(postRepository.findByIdForUpdate(post.getPostId())).thenReturn(Optional.of(post));
    when(boardRepository.findFirstByParentBoard_BoardIdAndBoardTypeAndBoardNameIgnoreCase(
        originalParentId, BoardType.NORMAL, "자유")).thenReturn(Optional.of(targetChild));
    when(boardRepository.findByIdForUpdate(targetChild.getBoardId())).thenReturn(Optional.of(targetChild));

    adminBoardService.restoreArchivedPost(post.getPostId());

    assertThat(post.getBoard()).isSameAs(targetChild);
    assertThat(post.getArchivedFromParentBoardId()).isNull();
    assertThat(post.getArchivedFromParentBoardName()).isNull();
    assertThat(post.getArchivedFromBoardName()).isNull();
  }

  @Test
  @DisplayName("아카이브 단건 복원 - 비아카이브 게시물/부모 ID 누락/대상 게시판 미일치 실패")
  void restoreArchivedPost_invalidStateOrMissingTarget_throws() {
    Board normalBoard = board(UUID.randomUUID(), "자유", null, BoardType.NORMAL);
    Post notArchived = Post.builder().postId(UUID.randomUUID()).board(normalBoard).build();
    when(postRepository.findByIdForUpdate(notArchived.getPostId())).thenReturn(Optional.of(notArchived));

    CustomException notArchivedEx = assertThrows(CustomException.class,
        () -> adminBoardService.restoreArchivedPost(notArchived.getPostId()));
    assertThat(notArchivedEx.getErrorCode()).isEqualTo(ErrorCode.POST_NOT_ARCHIVED);

    Post missingParentId = Post.builder()
        .postId(UUID.randomUUID())
        .board(archiveBoard)
        .archivedFromParentBoardName("커뮤니티")
        .archivedFromBoardName("자유")
        .build();
    when(postRepository.findByIdForUpdate(missingParentId.getPostId())).thenReturn(Optional.of(missingParentId));

    CustomException missingParentIdEx = assertThrows(CustomException.class,
        () -> adminBoardService.restoreArchivedPost(missingParentId.getPostId()));
    assertThat(missingParentIdEx.getErrorCode()).isEqualTo(ErrorCode.RESTORE_TARGET_BOARD_NOT_FOUND);

    Post missingTarget = Post.builder()
        .postId(UUID.randomUUID())
        .board(archiveBoard)
        .archivedFromParentBoardId(UUID.randomUUID())
        .archivedFromParentBoardName("커뮤니티")
        .archivedFromBoardName("자유")
        .build();
    when(postRepository.findByIdForUpdate(missingTarget.getPostId())).thenReturn(Optional.of(missingTarget));
    when(boardRepository.findFirstByParentBoard_BoardIdAndBoardTypeAndBoardNameIgnoreCase(
        missingTarget.getArchivedFromParentBoardId(), BoardType.NORMAL, "자유")).thenReturn(Optional.empty());

    CustomException missingEx = assertThrows(CustomException.class,
        () -> adminBoardService.restoreArchivedPost(missingTarget.getPostId()));
    assertThat(missingEx.getErrorCode()).isEqualTo(ErrorCode.RESTORE_TARGET_BOARD_NOT_FOUND);
  }

  @Test
  @DisplayName("아카이브 일괄 복원 - 성공 및 아카이브 부재 시 0건 반환")
  void restoreArchivedPostsByBoard_successAndEmptyArchive() {
    UUID parentId = UUID.randomUUID();
    UUID childId = UUID.randomUUID();
    Board parent = board(parentId, "커뮤니티", null, BoardType.NORMAL);
    Board child = board(childId, "자유", parent, BoardType.NORMAL);

    when(boardRepository.findByIdForUpdate(childId)).thenReturn(Optional.of(child));
    when(boardRepository.findByBoardType(BoardType.ARCHIVE)).thenReturn(Optional.of(archiveBoard));
    when(postRepository.restoreArchivedPosts(
        archiveBoard.getBoardId(), child, parentId, "자유")).thenReturn(3);

    ArchiveRestoreResponse res = adminBoardService.restoreArchivedPostsByBoard(childId);
    assertThat(res.targetBoardId()).isEqualTo(childId);
    assertThat(res.restoredCount()).isEqualTo(3);

    when(boardRepository.findByBoardType(BoardType.ARCHIVE)).thenReturn(Optional.empty());
    assertThat(adminBoardService.restoreArchivedPostsByBoard(childId).restoredCount()).isZero();
  }

  @Test
  @DisplayName("아카이브 일괄 복원 - 최상위 게시판은 INVALID_BOARD_TYPE, 아카이브 게시판은 BOARD_NOT_FOUND")
  void restoreArchivedPostsByBoard_rejectsTopLevelAndArchive() {
    Board topLevel = board(UUID.randomUUID(), "커뮤니티", null, BoardType.NORMAL);
    when(boardRepository.findByIdForUpdate(topLevel.getBoardId())).thenReturn(Optional.of(topLevel));
    when(boardRepository.findByIdForUpdate(archiveBoard.getBoardId())).thenReturn(Optional.of(archiveBoard));

    CustomException topEx = assertThrows(CustomException.class,
        () -> adminBoardService.restoreArchivedPostsByBoard(topLevel.getBoardId()));
    CustomException archiveEx = assertThrows(CustomException.class,
        () -> adminBoardService.restoreArchivedPostsByBoard(archiveBoard.getBoardId()));

    assertThat(topEx.getErrorCode()).isEqualTo(ErrorCode.INVALID_BOARD_TYPE);
    assertThat(archiveEx.getErrorCode()).isEqualTo(ErrorCode.BOARD_NOT_FOUND);
  }

  @Test
  @DisplayName("하위 게시판 생성 및 이름 변경 - 연속 공백 정규화 및 동일 부모 내 중복 차단")
  void subBoard_normalizesInternalWhitespaceAndRejectsDuplicate() {
    UUID parentId = UUID.randomUUID();
    UUID targetId = UUID.randomUUID();
    Board parent = board(parentId, "커뮤니티", null, BoardType.NORMAL);
    Board target = board(targetId, "기존이름", parent, BoardType.NORMAL);

    when(userRepository.findById(userId)).thenReturn(Optional.of(adminUser));
    when(boardRepository.findById(parentId)).thenReturn(Optional.of(parent));
    when(boardRepository.findByIdForUpdate(targetId)).thenReturn(Optional.of(target));

    when(boardRepository.existsByParentBoard_BoardIdAndBoardTypeAndBoardNameIgnoreCase(
        parentId, BoardType.NORMAL, "투자 연구")).thenReturn(false);
    when(boardRepository.existsByParentBoard_BoardIdAndBoardTypeAndBoardNameIgnoreCaseAndBoardIdNot(
        parentId, BoardType.NORMAL, "투자 연구", targetId)).thenReturn(false);

    adminBoardService.createBoard(
        BoardRequest.builder().boardName("  투자   연구  ").parentBoardId(parentId).build(), userId);
    ArgumentCaptor<Board> captor = ArgumentCaptor.forClass(Board.class);
    verify(boardRepository).save(captor.capture());
    assertThat(captor.getValue().getBoardName()).isEqualTo("투자 연구");

    adminBoardService.renameBoard(targetId, new BoardRenameRequest("  투자   연구  "));
    assertThat(target.getBoardName()).isEqualTo("투자 연구");

    when(boardRepository.existsByParentBoard_BoardIdAndBoardTypeAndBoardNameIgnoreCase(
        parentId, BoardType.NORMAL, "투자 연구")).thenReturn(true);
    when(boardRepository.existsByParentBoard_BoardIdAndBoardTypeAndBoardNameIgnoreCaseAndBoardIdNot(
        parentId, BoardType.NORMAL, "투자 연구", targetId)).thenReturn(true);

    CustomException createDupEx = assertThrows(CustomException.class,
        () -> adminBoardService.createBoard(
            BoardRequest.builder().boardName("투자   연구").parentBoardId(parentId).build(), userId));
    CustomException renameDupEx = assertThrows(CustomException.class,
        () -> adminBoardService.renameBoard(targetId, new BoardRenameRequest("투자   연구")));

    assertThat(createDupEx.getErrorCode()).isEqualTo(ErrorCode.DUPLICATE_BOARD_NAME);
    assertThat(renameDupEx.getErrorCode()).isEqualTo(ErrorCode.DUPLICATE_BOARD_NAME);
  }

  @Test
  @DisplayName("아카이브 게시물 영구 삭제 - postService.deleteArchivedPost 위임")
  void permanentlyDeleteArchivedPost_delegatesToPostService() {
    UUID postId = UUID.randomUUID();
    adminBoardService.permanentlyDeleteArchivedPost(postId);
    verify(postService).deleteArchivedPost(postId);
  }

  private Board board(UUID id, String name, Board parent, BoardType type) {
    return Board.builder()
        .boardId(id)
        .boardName(name)
        .parentBoard(parent)
        .boardType(type)
        .build();
  }
}
