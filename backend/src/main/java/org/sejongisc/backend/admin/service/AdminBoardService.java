package org.sejongisc.backend.admin.service;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.sejongisc.backend.admin.dto.BoardRenameRequest;
import org.sejongisc.backend.board.dto.BoardRequest;
import org.sejongisc.backend.board.entity.Board;
import org.sejongisc.backend.board.repository.BoardRepository;
import org.sejongisc.backend.board.repository.PostRepository;
import org.sejongisc.backend.board.service.PostService;
import org.sejongisc.backend.common.exception.CustomException;
import org.sejongisc.backend.common.exception.ErrorCode;
import org.sejongisc.backend.user.entity.User;
import org.sejongisc.backend.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminBoardService {

  private static final int MAX_BOARD_NAME_LENGTH = 50;
  private static final String ALL_BOARD_NAME = "전체";
  private static final String BOARD_SUFFIX = "게시판";
  private static final Set<String> RESERVED_BOARD_NAMES = Set.of(
      "disclosure", "disclosures", "write", "root");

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

    List<Board> children = boardRepository.findAllByParentBoardIdForUpdate(boardId);
    for (Board child : children) {
      postRepository.findPostIdsByBoardId(child.getBoardId())
          .forEach(postService::deletePostByAdmin);
    }
    postRepository.findPostIdsByBoardId(boardId)
        .forEach(postService::deletePostByAdmin);
    postRepository.flush();

    for (Board child : children) {
      boardRepository.deleteById(child.getBoardId());
    }
    boardRepository.flush();
    boardRepository.deleteById(boardId);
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
      exists = boardRepository.findAllByParentBoardIsNull().stream()
          .filter(existing -> excludeBoardId == null || !excludeBoardId.equals(existing.getBoardId()))
          .anyMatch(existing -> existing.getBoardName() != null
              && normalizeBoardName(existing.getBoardName()).equals(normalizedTarget));
    } else {
      exists = excludeBoardId == null
          ? boardRepository.existsByParentBoard_BoardIdAndBoardNameIgnoreCase(parentBoardId, boardName)
          : boardRepository.existsByParentBoard_BoardIdAndBoardNameIgnoreCaseAndBoardIdNot(
              parentBoardId, boardName, excludeBoardId);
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
}
