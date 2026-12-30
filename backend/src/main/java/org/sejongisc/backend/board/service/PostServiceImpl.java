package org.sejongisc.backend.board.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.sejongisc.backend.activity.entity.ActivityType;
import org.sejongisc.backend.activity.event.ActivityEvent;
import org.sejongisc.backend.board.dto.*;
import org.sejongisc.backend.board.entity.Board;
import org.sejongisc.backend.board.entity.BoardType;
import org.sejongisc.backend.board.entity.Comment;
import org.sejongisc.backend.board.entity.Post;
import org.sejongisc.backend.board.entity.PostAttachment;
import org.sejongisc.backend.board.entity.PostMediaType;
import org.sejongisc.backend.board.repository.*;
import org.sejongisc.backend.common.exception.CustomException;
import org.sejongisc.backend.common.exception.ErrorCode;
import org.sejongisc.backend.user.dto.UserInfoResponse;
import org.sejongisc.backend.user.entity.User;
import org.sejongisc.backend.user.repository.UserRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.domain.Sort.Direction;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class PostServiceImpl implements PostService {

  private final UserRepository userRepository;
  private final PostRepository postRepository;
  private final CommentRepository commentRepository;
  private final PostLikeRepository postLikeRepository;
  private final PostBookmarkRepository postBookmarkRepository;
  private final PostAttachmentRepository postAttachmentRepository;
  private final BoardRepository boardRepository;
  private final FileUploadService fileUploadService;
  private final PostContentService postContentService;
  private final PostMediaService postMediaService;
  private final ApplicationEventPublisher eventPublisher;

  // 게시물 작성
  @Override
  @Transactional
  public void savePost(PostRequest request, UUID userId) {
    Board board = boardRepository.findById(request.getBoardId())
        .orElseThrow(() -> new CustomException(ErrorCode.BOARD_NOT_FOUND));

    if (board.isArchive()) {
      throw new CustomException(ErrorCode.BOARD_NOT_FOUND);
    }

    // 최상위 게시판일 경우
    if (board.getParentBoard() == null) {
      log.error("최상위 게시판에는 게시물을 작성할 수 없습니다. boardId: {}", request.getBoardId());
      throw new CustomException(ErrorCode.INVALID_BOARD_TYPE);
    }

    PostContentService.NormalizedPostContent content = postContentService.fromPlainText(request.getContent());

    Post post = Post.builder()
        .user(userRepository.findById(userId)
            .orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND)))
        .board(board)
        .title(request.getTitle())
        .content(content.content())
        .contentFormat(content.contentFormat())
        .contentJson(content.contentJson())
        .contentHtml(content.contentHtml())
        .contentText(content.contentText())
        .anonymous(request.isAnonymous())
        .build();

    post = postRepository.save(post);

    User user = post.getUser();
    String username = request.isAnonymous() ? "익명" : user.getName();

    eventPublisher.publishEvent(new ActivityEvent(
            userId,
            username,
            ActivityType.BOARD_POST,
            "[" + post.getTitle() + "]글을 게시했습니다.",
            post.getPostId(),
            board.getBoardName()
    ));

    // 첨부파일 저장
    List<MultipartFile> files = request.getFiles();
    if (files != null && !files.isEmpty()) {
      for (MultipartFile file : files) {
        if (file != null && !file.isEmpty()) {
          String savedFilename = fileUploadService.store(file);
          String filePath = fileUploadService.getRootLocation().resolve(savedFilename).toString();

          PostAttachment attachment = PostAttachment.builder()
              .post(post)
              .savedFilename(savedFilename)
              .originalFilename(file.getOriginalFilename())
              .filePath(filePath)
              .build();
          postAttachmentRepository.save(attachment);
        }
      }
    }
  }

  // 리치 에디터 게시물 작성
  @Override
  @Transactional
  public void saveRichPost(RichPostRequest request, UUID userId) {
    Board board = boardRepository.findById(request.getBoardId())
        .orElseThrow(() -> new CustomException(ErrorCode.BOARD_NOT_FOUND));

    if (board.isArchive()) {
      throw new CustomException(ErrorCode.BOARD_NOT_FOUND);
    }

    if (board.getParentBoard() == null) {
      log.error("최상위 게시판에는 게시물을 작성할 수 없습니다. boardId: {}", request.getBoardId());
      throw new CustomException(ErrorCode.INVALID_BOARD_TYPE);
    }

    PostContentService.NormalizedPostContent content = postContentService.fromRichRequest(request);
    User user = userRepository.findById(userId)
        .orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));

    Post post = Post.builder()
        .user(user)
        .board(board)
        .title(request.getTitle())
        .content(content.content())
        .contentFormat(content.contentFormat())
        .contentJson(content.contentJson())
        .contentHtml(content.contentHtml())
        .contentText(content.contentText())
        .anonymous(request.isAnonymous())
        .build();

    post = postRepository.save(post);
    postMediaService.replacePostMedia(post, userId, request.getInlineMediaIds(), request.getAttachmentIds());

    publishPostActivity(post, userId, board, request.isAnonymous());
  }

  // 게시물 수정
  @Override
  @Transactional
  public void updatePost(PostRequest request, UUID postId, UUID userId) {
    Post post = postRepository.findById(postId)
        .orElseThrow(() -> new CustomException(ErrorCode.POST_NOT_FOUND));

    if (post.getBoard() != null && post.getBoard().isArchive()) {
      throw new CustomException(ErrorCode.POST_NOT_FOUND);
    }

    if (!post.getUser().getUserId().equals(userId)) {
      throw new CustomException(ErrorCode.INVALID_POST_OWNER);
    }

    PostContentService.NormalizedPostContent content = postContentService.fromPlainText(request.getContent());

    post.setTitle(request.getTitle());
    applyContent(post, content);
    post.setAnonymous(request.isAnonymous());

    // 기존 파일 중 요청에서 유지하지 않은 파일만 삭제
    List<PostAttachment> existingAttachments = postAttachmentRepository.findAllByPostPostId(postId);
    Set<UUID> retainedAttachmentIds = request.getExistingAttachmentIds() == null
        ? Set.of()
        : new HashSet<>(request.getExistingAttachmentIds());
    List<PostAttachment> attachmentsToDelete = existingAttachments.stream()
        .filter(attachment -> !retainedAttachmentIds.contains(attachment.getPostAttachmentId()))
        .toList();

    postAttachmentRepository.deleteAll(attachmentsToDelete);
    postMediaService.deleteAllByPost(postId);

    // 물리적 파일 삭제
    for (PostAttachment attachment : attachmentsToDelete) {
      fileUploadService.delete(attachment.getSavedFilename());
    }

    // 새 파일 저장
    List<MultipartFile> files = request.getFiles();
    if (files != null && !files.isEmpty()) {
      for (MultipartFile file : files) {
        if (file != null && !file.isEmpty()) {
          String savedFilename = fileUploadService.store(file);
          String filePath = fileUploadService.getRootLocation().resolve(savedFilename).toString();

          PostAttachment attachment = PostAttachment.builder()
              .post(post)
              .savedFilename(savedFilename)
              .originalFilename(file.getOriginalFilename())
              .filePath(filePath)
              .build();
          postAttachmentRepository.save(attachment);
        }
      }
    }
  }

  // 리치 에디터 게시물 수정
  @Override
  @Transactional
  public void updateRichPost(RichPostRequest request, UUID postId, UUID userId) {
    Post post = postRepository.findById(postId)
        .orElseThrow(() -> new CustomException(ErrorCode.POST_NOT_FOUND));

    if (post.getBoard() != null && post.getBoard().isArchive()) {
      throw new CustomException(ErrorCode.POST_NOT_FOUND);
    }

    if (!post.getUser().getUserId().equals(userId)) {
      throw new CustomException(ErrorCode.INVALID_POST_OWNER);
    }

    PostContentService.NormalizedPostContent content = postContentService.fromRichRequest(request);

    post.setTitle(request.getTitle());
    applyContent(post, content);
    post.setAnonymous(request.isAnonymous());
    postMediaService.replacePostMedia(post, userId, request.getInlineMediaIds(), request.getAttachmentIds());
  }

  // 게시물 삭제
  @Override
  @Transactional
  public void deletePost(UUID postId, UUID userId) {
    // 게시물 조회
    Post post = postRepository.findById(postId)
        .orElseThrow(() -> new CustomException(ErrorCode.POST_NOT_FOUND));

    if (post.getBoard() != null && post.getBoard().isArchive()) {
      throw new CustomException(ErrorCode.POST_NOT_FOUND);
    }

    // 작성자 확인
    if (!post.getUser().getUserId().equals(userId)) {
      throw new CustomException(ErrorCode.INVALID_POST_OWNER);
    }

    deletePostInternal(post);
  }

  // 아카이브 게시물 영구 삭제
  @Override
  @Transactional
  public void deleteArchivedPost(UUID postId) {
    Post post = postRepository.findByIdForUpdate(postId)
        .orElseThrow(() -> new CustomException(ErrorCode.POST_NOT_FOUND));

    if (post.getBoard() == null || !post.getBoard().isArchive()) {
      throw new CustomException(ErrorCode.POST_NOT_ARCHIVED);
    }

    deletePostInternal(post);
  }

  private void deletePostInternal(Post post) {
    UUID postId = post.getPostId();

    // DB에서 첨부파일 정보 조회
    List<PostAttachment> attachments = postAttachmentRepository.findAllByPostPostId(postId);

    // DB에서 첨부파일 정보 삭제
    postAttachmentRepository.deleteAllByPostPostId(postId);
    postMediaService.deleteAllByPost(postId);

    // 물리적 파일 삭제
    for (PostAttachment attachment : attachments) {
      fileUploadService.delete(attachment.getSavedFilename());
    }

    // 댓글 삭제
    commentRepository.deleteAllByPostPostId(postId);
    postLikeRepository.deleteAllByPostPostId(postId);
    postBookmarkRepository.deleteAllByPostPostId(postId);

    // 게시물 삭제
    postRepository.delete(post);
  }

  // 게시물 조회 (해당 게시판의 게시물)
  @Override
  @Transactional(readOnly = true)
  public Page<PostResponse> getPosts(UUID boardId, UUID userId, int pageNumber, int pageSize) {
    Pageable pageable = PageRequest.of(
        pageNumber,
        pageSize,
        Sort.by(Direction.DESC, "createdDate")
    );

    // 게시판 조회
    Board board = boardRepository.findById(boardId)
        .orElseThrow(() -> new CustomException(ErrorCode.BOARD_NOT_FOUND));

    if (board.isArchive()) {
      throw new CustomException(ErrorCode.BOARD_NOT_FOUND);
    }

    // 유저 조회 (좋아요/북마크 여부 확인용)
    User user = userRepository.findById(userId)
        .orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));

    // 해당 게시판의 게시물 조회
    Page<Post> posts = postRepository.findAllByBoard(board, pageable);

    return posts.map(post -> mapToPostResponse(post, user));
  }

  // 게시물 검색 (제목/내용)
  @Override
  @Transactional(readOnly = true)
  public Page<PostResponse> searchPosts(UUID boardId, UUID userId, String keyword, int pageNumber, int pageSize) {
    Pageable pageable = PageRequest.of(
        pageNumber,
        pageSize,
        Sort.by(Direction.DESC, "createdDate")
    );

    // 게시판 조회
    Board board = boardRepository.findById(boardId)
        .orElseThrow(() -> new CustomException(ErrorCode.BOARD_NOT_FOUND));

    if (board.isArchive()) {
      throw new CustomException(ErrorCode.BOARD_NOT_FOUND);
    }

    // 해당 키워드가 들어간 게시물 검색
    Page<Post> posts = postRepository.searchByBoardAndKeyword(
        board, keyword, pageable);

    // 유저 조회
    User user = userRepository.findById(userId)
        .orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));

    return posts.map(post -> mapToPostResponse(post, user));
  }

  // 게시물 상세 조회
  @Override
  @Transactional(readOnly = true)
  public PostResponse getPostDetail(UUID postId, UUID userId, int pageNumber, int pageSize) {
    // 게시물 조회
    Post post = postRepository.findById(postId)
        .orElseThrow(() -> new CustomException(ErrorCode.POST_NOT_FOUND));

    if (post.getBoard() != null && post.getBoard().isArchive()) {
      throw new CustomException(ErrorCode.POST_NOT_FOUND);
    }

    // 댓글 페이징을 위한 Pageable 객체 생성
    Pageable pageable = PageRequest.of(
        pageNumber,
        pageSize,
        Sort.by(Sort.Direction.ASC, "createdDate")
    );

    // 부모 댓글만 페이징하여 조회
    Page<Comment> parentComments = commentRepository
        .findAllByPostPostIdAndParentCommentIsNull(postId, pageable);

    // 부모 댓글을 CommentResponse DTO로 변환
    Page<CommentResponse> commentResponses = parentComments.map(parent -> {

      // 해당 부모 댓글의 자식 댓글 목록을 조회
      List<Comment> childComments = commentRepository.findByParentComment(parent);

      // 부모 객체 연결
      childComments.forEach(child -> child.setParentComment(parent));

      // 자식 댓글 목록을 CommentResponse DTO 리스트로 변환
      List<CommentResponse> replyResponses = childComments.stream()
          .map(CommentResponse::from)
          .toList();

      // 부모 댓글 DTO를 생성하며, 자식 DTO 리스트를 주입
      return CommentResponse.from(parent, replyResponses);
    });

    // 첨부 파일 조회
    List<PostAttachmentResponse> attachmentResponses = postAttachmentRepository.findAllByPostPostId(postId)
        .stream()
        .map(PostAttachmentResponse::of)
        .toList();

    // 유저 조회
    User user = userRepository.findById(userId)
        .orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));

    return getCommonPostBuilder(post, user)
        .comments(commentResponses)
        .attachments(attachmentResponses)
        .inlineImages(postMediaService.getPostMedia(postId, PostMediaType.INLINE_IMAGE))
        .fileAttachments(postMediaService.getPostMedia(postId, PostMediaType.FILE_ATTACHMENT))
        .build();
  }

  // 부모 게시판 조회
  @Override
  @Transactional(readOnly = true)
  public List<BoardResponse> getParentBoards() {
    List<Board> parentBoards = boardRepository.findAllByParentBoardIsNullAndBoardType(BoardType.NORMAL);

    return parentBoards.stream()
        .map(BoardResponse::from)
        .toList();
  }

  // 하위 게시판 조회
  @Transactional(readOnly = true)
  public List<BoardResponse> getChildBoards() {
    List<Board> childBoards = boardRepository.findAllByParentBoardIsNotNullAndBoardType(BoardType.NORMAL);

    return childBoards.stream()
        .map(BoardResponse::from)
        .toList();
  }

  private PostResponse.PostResponseBuilder getCommonPostBuilder(Post post, User user) {
    return PostResponse.builder()
        .postId(post.getPostId())
        .user(post.isAnonymous() ? getAnonymousUserInfo() : UserInfoResponse.from(post.getUser()))
        .anonymous(post.isAnonymous())
        .board(BoardResponse.from(post.getBoard()))
        .title(post.getTitle())
        .content(post.getContent())
        .contentFormat(postContentService.resolveFormat(post))
        .contentJson(postContentService.parseContentJson(post.getContentJson()))
        .contentHtml(postContentService.resolveContentHtml(post))
        .contentText(postContentService.resolveContentText(post))
        .publicVisible(post.isPublicVisible())
        .publicPublishedAt(post.getPublicPublishedAt())
        .bookmarkCount(post.getBookmarkCount())
        .likeCount(post.getLikeCount())
        .commentCount(post.getCommentCount())
        .createdDate(post.getCreatedDate())
        .updatedDate(post.getUpdatedDate())
        .isLiked(postLikeRepository.existsByUserUserIdAndPostPostId(user.getUserId(), post.getPostId()))
        .isBookmarked(postBookmarkRepository.existsByUserUserIdAndPostPostId(user.getUserId(), post.getPostId()));
  }

  /**
   * 회원 이름 "익명" 처리
   * 그 외 정보 모두 null로
   */
  private UserInfoResponse getAnonymousUserInfo() {
    return new UserInfoResponse(null, "익명", null, null, null, null, null, null, List.of());
  }

  private PostResponse mapToPostResponse(Post post, User user) {
    return getCommonPostBuilder(post, user)
        .build();
  }

  private void applyContent(Post post, PostContentService.NormalizedPostContent content) {
    post.setContent(content.content());
    post.setContentFormat(content.contentFormat());
    post.setContentJson(content.contentJson());
    post.setContentHtml(content.contentHtml());
    post.setContentText(content.contentText());
  }

  private void publishPostActivity(Post post, UUID userId, Board board, boolean anonymous) {
    User user = post.getUser();
    String username = anonymous ? "익명" : user.getName();

    eventPublisher.publishEvent(new ActivityEvent(
        userId,
        username,
        ActivityType.BOARD_POST,
        "[" + post.getTitle() + "]글을 게시했습니다.",
        post.getPostId(),
        board.getBoardName()
    ));
  }
}
