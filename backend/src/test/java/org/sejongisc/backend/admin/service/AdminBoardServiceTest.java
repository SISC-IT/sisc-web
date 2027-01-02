package org.sejongisc.backend.admin.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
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
import org.sejongisc.backend.admin.dto.BoardRenameRequest;
import org.sejongisc.backend.board.dto.BoardRequest;
import org.sejongisc.backend.board.entity.Board;
import org.sejongisc.backend.board.repository.BoardRepository;
import org.sejongisc.backend.board.repository.PostRepository;
import org.sejongisc.backend.board.service.PostService;
import org.sejongisc.backend.common.exception.CustomException;
import org.sejongisc.backend.common.exception.ErrorCode;
import org.sejongisc.backend.user.entity.Role;
import org.sejongisc.backend.user.entity.User;
import org.sejongisc.backend.user.repository.UserRepository;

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

  @BeforeEach
  void setUp() {
    userId = UUID.randomUUID();
    adminUser = User.builder()
        .userId(userId)
        .name("Admin")
        .email("admin@example.com")
        .role(Role.SYSTEM_ADMIN)
        .build();
  }

  @Test
  @DisplayName("게시판 생성 - 최상위 및 하위 게시판 성공 (이름 공백 정규화)")
  void createBoard_topLevelAndSubBoard_success() {
    Board parent = board(UUID.randomUUID(), "커뮤니티", null);
    when(userRepository.findById(userId)).thenReturn(Optional.of(adminUser));
    when(boardRepository.findById(parent.getBoardId())).thenReturn(Optional.of(parent));

    adminBoardService.createBoard(BoardRequest.builder().boardName("  리서치  ").build(), userId);
    adminBoardService.createBoard(
        BoardRequest.builder().boardName("  투자   연구  ").parentBoardId(parent.getBoardId()).build(),
        userId
    );

    ArgumentCaptor<Board> captor = ArgumentCaptor.forClass(Board.class);
    verify(boardRepository, times(2)).save(captor.capture());

    List<Board> saved = captor.getAllValues();
    assertThat(saved.get(0).getBoardName()).isEqualTo("리서치");
    assertThat(saved.get(0).getParentBoard()).isNull();

    assertThat(saved.get(1).getBoardName()).isEqualTo("투자 연구");
    assertThat(saved.get(1).getParentBoard()).isSameAs(parent);
  }

  @ParameterizedTest
  @NullSource
  @ValueSource(strings = {"", "   ", "게시판", "  게시판  ", "!!!", "게시판!"})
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
      "write!, RESERVED_BOARD_NAME",
      "%77rite, RESERVED_BOARD_NAME",
      "write 게시판!, RESERVED_BOARD_NAME",
      "root, RESERVED_BOARD_NAME",
      "전체, PROTECTED_BOARD",
      "전체 게시판, PROTECTED_BOARD",
      "전체!, PROTECTED_BOARD"
  })
  @DisplayName("게시판 생성 - 예약어 및 최상위 '전체' 이름 거부")
  void createBoard_reservedOrAllName_throws(String name, ErrorCode expected) {
    when(userRepository.findById(userId)).thenReturn(Optional.of(adminUser));

    CustomException ex = assertThrows(CustomException.class,
        () -> adminBoardService.createBoard(BoardRequest.builder().boardName(name).build(), userId));
    assertThat(ex.getErrorCode()).isEqualTo(expected);
  }

  @Test
  @DisplayName("하위 게시판 생성/이름 변경 - 최상위 URL 예약어/특수문자 제한 미적용")
  void subBoard_allowsTopLevelRestrictedNames() {
    Board parent = board(UUID.randomUUID(), "커뮤니티", null);
    Board target = board(UUID.randomUUID(), "구이름", parent);
    when(userRepository.findById(userId)).thenReturn(Optional.of(adminUser));
    when(boardRepository.findById(parent.getBoardId())).thenReturn(Optional.of(parent));
    when(boardRepository.findByIdForUpdate(target.getBoardId())).thenReturn(Optional.of(target));

    for (String name : List.of("write", "전체")) {
      adminBoardService.createBoard(
          BoardRequest.builder().boardName(name).parentBoardId(parent.getBoardId()).build(), userId);
      adminBoardService.renameBoard(target.getBoardId(), new BoardRenameRequest(name));
      assertThat(target.getBoardName()).isEqualTo(name);
    }
    ArgumentCaptor<Board> captor = ArgumentCaptor.forClass(Board.class);
    verify(boardRepository, times(2)).save(captor.capture());
    assertThat(captor.getAllValues()).extracting(Board::getBoardName).containsExactly("write", "전체");
  }

  @Test
  @DisplayName("게시판 생성 - 3단계(손자) 게시판 생성 거부 (INVALID_BOARD_TYPE)")
  void createBoard_grandchildBoard_throwsInvalidBoardType() {
    Board root = board(UUID.randomUUID(), "커뮤니티", null);
    Board child = board(UUID.randomUUID(), "자유", root);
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
    Board parent = board(parentId, "커뮤니티", null);
    Board research = board(UUID.randomUUID(), "리서치", null);
    Board ab = board(UUID.randomUUID(), "A B", null);
    Board legacyNull = board(UUID.randomUUID(), null, null);
    when(userRepository.findById(userId)).thenReturn(Optional.of(adminUser));
    when(boardRepository.findAllByParentBoardIsNull()).thenReturn(List.of(parent, research, ab, legacyNull));
    when(boardRepository.findById(parentId)).thenReturn(Optional.of(parent));
    when(boardRepository.existsByParentBoard_BoardIdAndBoardNameIgnoreCase(parentId, "자유"))
        .thenReturn(true);

    CustomException topEx = assertThrows(CustomException.class,
        () -> adminBoardService.createBoard(BoardRequest.builder().boardName("커뮤니티").build(), userId));
    CustomException normalizedEx = assertThrows(CustomException.class,
        () -> adminBoardService.createBoard(BoardRequest.builder().boardName("리서치  게시판").build(), userId));
    CustomException routeEx = assertThrows(CustomException.class,
        () -> adminBoardService.createBoard(BoardRequest.builder().boardName("A_B").build(), userId));
    CustomException subEx = assertThrows(CustomException.class,
        () -> adminBoardService.createBoard(
            BoardRequest.builder().boardName("자유").parentBoardId(parentId).build(), userId));

    assertThat(topEx.getErrorCode()).isEqualTo(ErrorCode.DUPLICATE_BOARD_NAME);
    assertThat(normalizedEx.getErrorCode()).isEqualTo(ErrorCode.DUPLICATE_BOARD_NAME);
    assertThat(routeEx.getErrorCode()).isEqualTo(ErrorCode.DUPLICATE_BOARD_NAME);
    assertThat(subEx.getErrorCode()).isEqualTo(ErrorCode.DUPLICATE_BOARD_NAME);
  }

  @Test
  @DisplayName("게시판 이름 변경 - 성공 (잠금 후 공백 정규화 반영)")
  void renameBoard_success() {
    Board parent = board(UUID.randomUUID(), "커뮤니티", null);
    Board target = board(UUID.randomUUID(), "구이름", parent);
    when(boardRepository.findByIdForUpdate(target.getBoardId())).thenReturn(Optional.of(target));
    when(boardRepository.existsByParentBoard_BoardIdAndBoardNameIgnoreCaseAndBoardIdNot(
        parent.getBoardId(), "새 이름", target.getBoardId())).thenReturn(false);

    adminBoardService.renameBoard(target.getBoardId(), new BoardRenameRequest("  새   이름  "));

    assertThat(target.getBoardName()).isEqualTo("새 이름");
  }

  @ParameterizedTest
  @ValueSource(strings = {"전체", "전체 게시판"})
  @DisplayName("게시판 이름 변경 - 보호 게시판 거부 (PROTECTED_BOARD)")
  void renameBoard_protectedBoard_throws(String name) {
    Board target = board(UUID.randomUUID(), name, null);
    when(boardRepository.findByIdForUpdate(target.getBoardId())).thenReturn(Optional.of(target));

    CustomException ex = assertThrows(CustomException.class,
        () -> adminBoardService.renameBoard(target.getBoardId(), new BoardRenameRequest("변경")));
    assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.PROTECTED_BOARD);
  }

  @Test
  @DisplayName("게시판 이름 변경 - 최상위 '전체' 변경/예약어/빈 세그먼트/중복 거부")
  void renameBoard_invalidTargets_throw() {
    Board topLevel = board(UUID.randomUUID(), "커뮤니티", null);
    Board research = board(UUID.randomUUID(), "리서치", null);
    Board ab = board(UUID.randomUUID(), "A B", null);
    when(boardRepository.findByIdForUpdate(topLevel.getBoardId())).thenReturn(Optional.of(topLevel));
    when(boardRepository.findAllByParentBoardIsNull()).thenReturn(List.of(topLevel, research, ab));

    assertThat(assertThrows(CustomException.class,
        () -> adminBoardService.renameBoard(topLevel.getBoardId(), new BoardRenameRequest("전체!")))
        .getErrorCode()).isEqualTo(ErrorCode.PROTECTED_BOARD);
    assertThat(assertThrows(CustomException.class,
        () -> adminBoardService.renameBoard(topLevel.getBoardId(), new BoardRenameRequest("write!")))
        .getErrorCode()).isEqualTo(ErrorCode.RESERVED_BOARD_NAME);
    assertThat(assertThrows(CustomException.class,
        () -> adminBoardService.renameBoard(topLevel.getBoardId(), new BoardRenameRequest("!!!")))
        .getErrorCode()).isEqualTo(ErrorCode.INVALID_INPUT_VALUE);
    assertThat(assertThrows(CustomException.class,
        () -> adminBoardService.renameBoard(topLevel.getBoardId(), new BoardRenameRequest("리서치 게시판")))
        .getErrorCode()).isEqualTo(ErrorCode.DUPLICATE_BOARD_NAME);
    assertThat(assertThrows(CustomException.class,
        () -> adminBoardService.renameBoard(topLevel.getBoardId(), new BoardRenameRequest("A_B")))
        .getErrorCode()).isEqualTo(ErrorCode.DUPLICATE_BOARD_NAME);
  }

  @Test
  @DisplayName("하위 게시판 이름 변경 - 동일 부모 내 중복 이름 거부")
  void renameBoard_duplicateSubBoard_throws() {
    UUID parentId = UUID.randomUUID();
    UUID targetId = UUID.randomUUID();
    Board parent = board(parentId, "커뮤니티", null);
    Board target = board(targetId, "기존이름", parent);
    when(boardRepository.findByIdForUpdate(targetId)).thenReturn(Optional.of(target));
    when(boardRepository.existsByParentBoard_BoardIdAndBoardNameIgnoreCaseAndBoardIdNot(
        parentId, "투자 연구", targetId)).thenReturn(true);

    CustomException ex = assertThrows(CustomException.class,
        () -> adminBoardService.renameBoard(targetId, new BoardRenameRequest("투자   연구")));
    assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.DUPLICATE_BOARD_NAME);
  }

  @Test
  @DisplayName("게시판 삭제 - 게시글 삭제 -> post flush -> 자식 삭제 -> board flush -> 부모 삭제 순서 보장")
  void deleteBoard_deletesPostsFlushesThenChildrenFlushesThenParent() {
    UUID targetId = UUID.randomUUID();
    UUID childId = UUID.randomUUID();
    UUID childPostId = UUID.randomUUID();
    UUID parentPostId = UUID.randomUUID();
    Board target = board(targetId, "커뮤니티", null);
    Board child = board(childId, "자유", target);

    when(boardRepository.findByIdForUpdate(targetId)).thenReturn(Optional.of(target));
    when(boardRepository.findAllByParentBoardIdForUpdate(targetId)).thenReturn(List.of(child));
    when(postRepository.findPostIdsByBoardId(childId)).thenReturn(List.of(childPostId));
    when(postRepository.findPostIdsByBoardId(targetId)).thenReturn(List.of(parentPostId));

    adminBoardService.deleteBoard(targetId);

    InOrder order = inOrder(postRepository, postService, boardRepository);
    order.verify(postService).deletePostByAdmin(childPostId);
    order.verify(postService).deletePostByAdmin(parentPostId);
    order.verify(postRepository).flush();
    order.verify(boardRepository).deleteById(childId);
    order.verify(boardRepository).flush();
    order.verify(boardRepository).deleteById(targetId);
  }

  @ParameterizedTest
  @ValueSource(strings = {"전체", "전체 게시판"})
  @DisplayName("게시판 삭제 - 보호 게시판 거부 (PROTECTED_BOARD)")
  void deleteBoard_protectedBoard_throws(String name) {
    Board target = board(UUID.randomUUID(), name, null);
    when(boardRepository.findByIdForUpdate(target.getBoardId())).thenReturn(Optional.of(target));

    CustomException ex = assertThrows(CustomException.class,
        () -> adminBoardService.deleteBoard(target.getBoardId()));
    assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.PROTECTED_BOARD);
    verify(postService, never()).deletePostByAdmin(any());
    verify(boardRepository, never()).deleteById(any());
  }

  private Board board(UUID id, String name, Board parent) {
    return Board.builder()
        .boardId(id)
        .boardName(name)
        .parentBoard(parent)
        .build();
  }
}
