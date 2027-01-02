package org.sejongisc.backend.admin.service;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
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
      validateDuplicateSubBoardName(parentBoard.getBoardId(), trimmedName, null);
    } else {
      String routeSegment = validateAndResolveTopLevelRouteSegment(trimmedName);
      validateDuplicateTopLevelRoute(routeSegment, null);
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
    if (board.getParentBoard() == null) {
      String routeSegment = validateAndResolveTopLevelRouteSegment(trimmedName);
      validateDuplicateTopLevelRoute(routeSegment, boardId);
    } else {
      validateDuplicateSubBoardName(board.getParentBoard().getBoardId(), trimmedName, boardId);
    }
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
    String trimmed = normalizeWhitespace(rawName);
    if (trimmed.isEmpty() || trimmed.length() > MAX_BOARD_NAME_LENGTH) {
      throw new CustomException(ErrorCode.INVALID_INPUT_VALUE);
    }
    return trimmed;
  }

  private String validateAndResolveTopLevelRouteSegment(String trimmedName) {
    String routeSegment = resolveTopLevelRouteSegment(trimmedName);
    if (routeSegment == null) {
      throw new CustomException(ErrorCode.INVALID_INPUT_VALUE);
    }
    if (ALL_BOARD_NAME.equals(routeSegment)) {
      throw new CustomException(ErrorCode.PROTECTED_BOARD);
    }
    if (RESERVED_BOARD_NAMES.contains(routeSegment)) {
      throw new CustomException(ErrorCode.RESERVED_BOARD_NAME);
    }
    return routeSegment;
  }

  private void validateNotProtected(Board board) {
    if (board.getParentBoard() == null
        && board.getBoardName() != null
        && isAllBoardName(board.getBoardName())) {
      throw new CustomException(ErrorCode.PROTECTED_BOARD);
    }
  }

  private void validateDuplicateTopLevelRoute(String routeSegment, UUID excludeBoardId) {
    boolean exists = boardRepository.findAllByParentBoardIsNull().stream()
        .filter(existing -> excludeBoardId == null || !excludeBoardId.equals(existing.getBoardId()))
        .anyMatch(existing -> existing.getBoardName() != null
            && routeSegment.equals(resolveTopLevelRouteSegment(existing.getBoardName())));
    if (exists) {
      throw new CustomException(ErrorCode.DUPLICATE_BOARD_NAME);
    }
  }

  private void validateDuplicateSubBoardName(UUID parentBoardId, String boardName, UUID excludeBoardId) {
    boolean exists = excludeBoardId == null
        ? boardRepository.existsByParentBoard_BoardIdAndBoardNameIgnoreCase(parentBoardId, boardName)
        : boardRepository.existsByParentBoard_BoardIdAndBoardNameIgnoreCaseAndBoardIdNot(
            parentBoardId, boardName, excludeBoardId);
    if (exists) {
      throw new CustomException(ErrorCode.DUPLICATE_BOARD_NAME);
    }
  }

  private String resolveTopLevelRouteSegment(String boardName) {
    String normalized = normalizeWhitespace(boardName);
    if (normalized.isEmpty()) return null;
    if (isAllBoardName(normalized)) return ALL_BOARD_NAME;
    String first = normalizeBoardRouteSegment(stripBoardSuffix(normalized));
    return first == null ? null : normalizeBoardRouteSegment(first);
  }

  private String normalizeBoardRouteSegment(String segment) {
    String baseName = stripBoardSuffix(safeDecodeURIComponent(segment));
    if (isAllBoardName(baseName)) return ALL_BOARD_NAME;
    String urlSafe = baseName.toLowerCase(Locale.ROOT)
        .replaceAll("[^a-z0-9\\u3131-\\u318e\\uac00-\\ud7a3-]+", "-")
        .replaceAll("-+", "-")
        .replaceAll("^-|-$", "");
    return urlSafe.isEmpty() ? null : urlSafe;
  }

  private boolean isAllBoardName(String name) {
    return ALL_BOARD_NAME.equals(stripBoardSuffix(name));
  }

  private String normalizeWhitespace(String value) {
    return value.trim().replaceAll("\\s+", " ");
  }

  private String stripBoardSuffix(String value) {
    return normalizeWhitespace(value).replaceAll("\\s*" + BOARD_SUFFIX + "$", "").trim();
  }

  private String safeDecodeURIComponent(String value) {
    try {
      return URLDecoder.decode(value.replace("+", "%2B"), StandardCharsets.UTF_8);
    } catch (IllegalArgumentException e) {
      return value;
    }
  }
}
