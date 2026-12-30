package org.sejongisc.backend.admin.service;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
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
import org.sejongisc.backend.user.entity.User;
import org.sejongisc.backend.user.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminBoardService {

  private static final int MAX_BOARD_NAME_LENGTH = 50;
  private static final String ARCHIVE_BOARD_NAME = "아카이브";
  private static final String ALL_BOARD_NAME = "전체";
  private static final String BOARD_SUFFIX = "게시판";
  private static final Set<String> RESERVED_BOARD_NAMES = Set.of(
      "disclosure", "disclosures", "write", "root", ARCHIVE_BOARD_NAME);

  private final UserRepository userRepository;
  private final PostRepository postRepository;
  private final BoardRepository boardRepository;
  private final PostService postService;

  @Transactional
  public void createBoard(BoardRequest request, UUID userId) {
    User user = userRepository.findById(userId)
        .orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));

    String trimmedName = validateAndTrimBoardName(request.getBoardName());

    Board parentBoard = null;
    if (request.getParentBoardId() != null) {
      parentBoard = boardRepository.findById(request.getParentBoardId())
          .orElseThrow(() -> new CustomException(ErrorCode.BOARD_NOT_FOUND));
      if (parentBoard.isArchive()) {
        throw new CustomException(ErrorCode.PROTECTED_BOARD);
      }
      if (parentBoard.getParentBoard() != null) {
        throw new CustomException(ErrorCode.INVALID_BOARD_TYPE);
      }
      validateDuplicateSiblingName(parentBoard.getBoardId(), trimmedName, null);
    } else {
      if (isAllBoardName(trimmedName)) {
        throw new CustomException(ErrorCode.PROTECTED_BOARD);
      }
      validateDuplicateSiblingName(null, trimmedName, null);
    }

    Board board = Board.builder()
        .boardName(trimmedName)
        .createdBy(user)
        .parentBoard(parentBoard)
        .boardType(BoardType.NORMAL)
        .build();

    boardRepository.save(board);
  }

  @Transactional
  public void renameBoard(UUID boardId, BoardRenameRequest request) {
    Board board = boardRepository.findByIdForUpdate(boardId)
        .orElseThrow(() -> new CustomException(ErrorCode.BOARD_NOT_FOUND));

    validateNotProtected(board);

    String trimmedName = validateAndTrimBoardName(request.boardName());
    UUID parentBoardId = board.getParentBoard() != null ? board.getParentBoard().getBoardId() : null;
    if (parentBoardId == null && isAllBoardName(trimmedName)) {
      throw new CustomException(ErrorCode.PROTECTED_BOARD);
    }

    validateDuplicateSiblingName(parentBoardId, trimmedName, boardId);
    board.rename(trimmedName);
  }

  @Transactional
  public void deleteBoard(UUID boardId) {
    Board targetBoard = boardRepository.findByIdForUpdate(boardId)
        .orElseThrow(() -> new CustomException(ErrorCode.BOARD_NOT_FOUND));

    validateNotProtected(targetBoard);

    UUID targetParentId = targetBoard.getParentBoard() != null
        ? targetBoard.getParentBoard().getBoardId()
        : null;
    String targetParentName = targetBoard.getParentBoard() != null
        ? targetBoard.getParentBoard().getBoardName()
        : null;
    String targetBoardName = targetBoard.getBoardName();

    Board archiveBoard = boardRepository.findByBoardType(BoardType.ARCHIVE)
        .orElseGet(() -> boardRepository.saveAndFlush(Board.builder()
            .boardName(ARCHIVE_BOARD_NAME)
            .boardType(BoardType.ARCHIVE)
            .build()));

    // bulk modifying 쿼리(movePostsToArchive)가 영속성 컨텍스트를 초기화하므로 사전에 메타데이터를 스냅샷
    List<ChildBoardSnapshot> childSnapshots = boardRepository.findAllByParentBoardIdForUpdate(boardId).stream()
        .map(child -> new ChildBoardSnapshot(child.getBoardId(), child.getBoardName()))
        .toList();

    for (ChildBoardSnapshot child : childSnapshots) {
      postRepository.movePostsToArchive(
          child.boardId(), archiveBoard, boardId, targetBoardName, child.boardName());
    }
    postRepository.movePostsToArchive(
        boardId, archiveBoard, targetParentId, targetParentName, targetBoardName);

    for (ChildBoardSnapshot child : childSnapshots) {
      boardRepository.deleteById(child.boardId());
    }
    boardRepository.flush();
    boardRepository.deleteById(boardId);
  }

  public Page<ArchivedPostResponse> getArchivedPosts(Pageable pageable) {
    return boardRepository.findByBoardType(BoardType.ARCHIVE)
        .map(archiveBoard -> postRepository.findAllByBoard(archiveBoard, pageable)
            .map(ArchivedPostResponse::from))
        .orElseGet(() -> Page.empty(pageable));
  }

  @Transactional
  public void restoreArchivedPost(UUID postId) {
    Post post = postRepository.findByIdForUpdate(postId)
        .orElseThrow(() -> new CustomException(ErrorCode.POST_NOT_FOUND));

    if (post.getBoard() == null || !post.getBoard().isArchive()) {
      throw new CustomException(ErrorCode.POST_NOT_ARCHIVED);
    }

    String archivedBoardName = post.getArchivedFromBoardName();
    if (archivedBoardName == null || archivedBoardName.isBlank()) {
      throw new CustomException(ErrorCode.RESTORE_TARGET_BOARD_NOT_FOUND);
    }

    if (post.getArchivedFromParentBoardId() == null) {
      throw new CustomException(ErrorCode.RESTORE_TARGET_BOARD_NOT_FOUND);
    }

    Board targetBoard = boardRepository
        .findFirstByParentBoard_BoardIdAndBoardTypeAndBoardNameIgnoreCase(
            post.getArchivedFromParentBoardId(), BoardType.NORMAL, archivedBoardName)
        .flatMap(board -> boardRepository.findByIdForUpdate(board.getBoardId()))
        .orElseThrow(() -> new CustomException(ErrorCode.RESTORE_TARGET_BOARD_NOT_FOUND));

    if (targetBoard.isArchive() || targetBoard.getParentBoard() == null) {
      throw new CustomException(ErrorCode.RESTORE_TARGET_BOARD_NOT_FOUND);
    }

    post.restoreTo(targetBoard);
  }

  @Transactional
  public ArchiveRestoreResponse restoreArchivedPostsByBoard(UUID targetBoardId) {
    Board targetBoard = boardRepository.findByIdForUpdate(targetBoardId)
        .orElseThrow(() -> new CustomException(ErrorCode.BOARD_NOT_FOUND));

    if (targetBoard.isArchive()) {
      throw new CustomException(ErrorCode.BOARD_NOT_FOUND);
    }
    Board parentBoard = targetBoard.getParentBoard();
    if (parentBoard == null || parentBoard.isArchive()) {
      throw new CustomException(ErrorCode.INVALID_BOARD_TYPE);
    }

    UUID parentBoardId = parentBoard.getBoardId();
    String targetBoardName = targetBoard.getBoardName();

    Optional<Board> archiveBoard = boardRepository.findByBoardType(BoardType.ARCHIVE);
    if (archiveBoard.isEmpty()) {
      return new ArchiveRestoreResponse(targetBoardId, 0);
    }

    int restoredCount = postRepository.restoreArchivedPosts(
        archiveBoard.get().getBoardId(),
        targetBoard,
        parentBoardId,
        targetBoardName);

    return new ArchiveRestoreResponse(targetBoardId, restoredCount);
  }

  @Transactional
  public void permanentlyDeleteArchivedPost(UUID postId) {
    postService.deleteArchivedPost(postId);
  }

  private String validateAndTrimBoardName(String rawName) {
    if (rawName == null) {
      throw new CustomException(ErrorCode.INVALID_INPUT_VALUE);
    }
    String trimmed = rawName.trim().replaceAll("\\s+", " ");
    if (trimmed.isEmpty() || trimmed.length() > MAX_BOARD_NAME_LENGTH) {
      throw new CustomException(ErrorCode.INVALID_INPUT_VALUE);
    }
    String normalized = normalizeBoardName(trimmed);
    if (normalized.isEmpty()) {
      throw new CustomException(ErrorCode.INVALID_INPUT_VALUE);
    }
    if (RESERVED_BOARD_NAMES.contains(normalized)) {
      throw new CustomException(ErrorCode.RESERVED_BOARD_NAME);
    }
    return trimmed;
  }

  private void validateNotProtected(Board board) {
    if (board.isArchive()) {
      throw new CustomException(ErrorCode.PROTECTED_BOARD);
    }
    if (board.getParentBoard() == null
        && board.getBoardName() != null
        && isAllBoardName(board.getBoardName())) {
      throw new CustomException(ErrorCode.PROTECTED_BOARD);
    }
  }

  private void validateDuplicateSiblingName(UUID parentBoardId, String boardName, UUID excludeBoardId) {
    boolean exists;
    if (parentBoardId == null) {
      String normalizedTarget = normalizeBoardName(boardName);
      exists = boardRepository.findAllByParentBoardIsNullAndBoardType(BoardType.NORMAL).stream()
          .filter(existing -> excludeBoardId == null || !excludeBoardId.equals(existing.getBoardId()))
          .anyMatch(existing -> existing.getBoardName() != null
              && normalizeBoardName(existing.getBoardName()).equals(normalizedTarget));
    } else {
      exists = excludeBoardId == null
          ? boardRepository.existsByParentBoard_BoardIdAndBoardTypeAndBoardNameIgnoreCase(
              parentBoardId, BoardType.NORMAL, boardName)
          : boardRepository.existsByParentBoard_BoardIdAndBoardTypeAndBoardNameIgnoreCaseAndBoardIdNot(
              parentBoardId, BoardType.NORMAL, boardName, excludeBoardId);
    }
    if (exists) {
      throw new CustomException(ErrorCode.DUPLICATE_BOARD_NAME);
    }
  }

  private boolean isAllBoardName(String name) {
    return ALL_BOARD_NAME.equals(normalizeBoardName(name));
  }

  private String normalizeBoardName(String name) {
    String normalized = name.trim().replaceAll("\\s+", " ");
    if (normalized.endsWith(BOARD_SUFFIX)) {
      normalized = normalized.substring(0, normalized.length() - BOARD_SUFFIX.length()).trim();
    }
    return normalized.toLowerCase(Locale.ROOT);
  }

  private record ChildBoardSnapshot(UUID boardId, String boardName) {
  }
}
