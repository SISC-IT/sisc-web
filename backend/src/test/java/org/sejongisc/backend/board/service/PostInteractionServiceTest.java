package org.sejongisc.backend.board.service;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.sejongisc.backend.activity.event.ActivityEvent;
import org.sejongisc.backend.board.dto.CommentRequest;
import org.sejongisc.backend.board.entity.Board;
import org.sejongisc.backend.board.entity.BoardType;
import org.sejongisc.backend.board.entity.Comment;
import org.sejongisc.backend.board.entity.Post;
import org.sejongisc.backend.board.entity.PostBookmark;
import org.sejongisc.backend.board.entity.PostLike;
import org.sejongisc.backend.board.repository.CommentRepository;
import org.sejongisc.backend.board.repository.PostBookmarkRepository;
import org.sejongisc.backend.board.repository.PostLikeRepository;
import org.sejongisc.backend.board.repository.PostRepository;
import org.sejongisc.backend.common.exception.CustomException;
import org.sejongisc.backend.common.exception.ErrorCode;
import org.sejongisc.backend.user.repository.UserRepository;
import org.sejongisc.backend.user.entity.Role;
import org.sejongisc.backend.user.entity.User;
import org.springframework.context.ApplicationEventPublisher;

@ExtendWith(MockitoExtension.class)
class PostInteractionServiceTest {

  @InjectMocks
  private PostInteractionService postInteractionService;

  @Mock
  private UserRepository userRepository;
  @Mock
  private PostRepository postRepository;
  @Mock
  private CommentRepository commentRepository;
  @Mock
  private PostLikeRepository postLikeRepository;
  @Mock
  private PostBookmarkRepository postBookmarkRepository;
  @Mock
  private ApplicationEventPublisher eventPublisher;

  // 테스트용 공유 객체
  private User mockUser;
  private User mockAdmin;
  private User mockOtherUser;
  private Board mockBoard;
  private Post mockPost;
  private Comment mockParentComment;
  private Comment mockChildComment;

  private UUID userId;
  private UUID adminId;
  private UUID otherUserId;
  private UUID postId;
  private UUID parentCommentId;
  private UUID childCommentId;

  @BeforeEach
  void setUp() {
    // 사용자 UUID
    userId = UUID.randomUUID();
    adminId = UUID.randomUUID();
    otherUserId = UUID.randomUUID();

    // 엔티티 UUID
    postId = UUID.randomUUID();
    parentCommentId = UUID.randomUUID();
    childCommentId = UUID.randomUUID();

    // Mock 사용자 객체
    mockUser = User.builder().userId(userId).name("테스트 유저").role(Role.TEAM_MEMBER).build();
    mockAdmin = User.builder().userId(adminId).name("관리자").role(Role.PRESIDENT).build();
    mockOtherUser = User.builder().userId(otherUserId).name("다른 유저").role(Role.TEAM_MEMBER).build();

    mockBoard = Board.builder()
        .boardId(UUID.randomUUID())
        .boardName("자유게시판")
        .build();

    // Mock 엔티티 객체 (모든 카운트를 Integer 0으로 초기화)
    mockPost = Post.builder()
        .postId(postId)
        .board(mockBoard)
        .title("동시성 테스트 글")
        .likeCount(0)
        .commentCount(0)
        .bookmarkCount(0)
        .build();

    mockParentComment = Comment.builder()
        .commentId(parentCommentId)
        .user(mockUser)
        .post(mockPost)
        .parentComment(null) // 부모 댓글임
        .build();

    mockChildComment = Comment.builder()
        .commentId(childCommentId)
        .user(mockOtherUser)
        .post(mockPost)
        .parentComment(mockParentComment) // 자식 댓글임
        .build();
  }

  @Test
  @DisplayName("댓글 작성 - 성공 (원댓글)")
  void createComment_Success_Parent() {
    // given
    CommentRequest request = new CommentRequest(postId, "새 댓글", false, null);
    mockPost.setCommentCount(5); // 초기 댓글 수 (Integer)

    // Mocking
    when(postRepository.findByIdWithBoard(postId)).thenReturn(Optional.of(mockPost));
    when(userRepository.findById(userId)).thenReturn(Optional.of(mockUser));

    // when
    postInteractionService.createComment(request, userId);

    // then
    ArgumentCaptor<Comment> commentCaptor = ArgumentCaptor.forClass(Comment.class);
    verify(commentRepository, times(1)).save(commentCaptor.capture());

    Comment savedComment = commentCaptor.getValue();
    assertThat(savedComment.getContent()).isEqualTo("새 댓글");
    assertThat(savedComment.getUser()).isEqualTo(mockUser);
    assertThat(savedComment.getParentComment()).isNull();

    // Count 검증 (Integer)
    assertThat(mockPost.getCommentCount()).isEqualTo(6);
  }

  @Test
  @DisplayName("댓글 작성 - 성공 (대댓글)")
  void createComment_Success_Child() {
    // given
    CommentRequest request = new CommentRequest(postId, "대댓글", false, parentCommentId);
    mockPost.setCommentCount(5); // (Integer)

    // Mocking
    when(postRepository.findByIdWithBoard(postId)).thenReturn(Optional.of(mockPost));
    when(userRepository.findById(userId)).thenReturn(Optional.of(mockUser));
    when(commentRepository.findById(parentCommentId)).thenReturn(Optional.of(mockParentComment));

    // when
    postInteractionService.createComment(request, userId);

    // then
    ArgumentCaptor<Comment> commentCaptor = ArgumentCaptor.forClass(Comment.class);
    verify(commentRepository, times(1)).save(commentCaptor.capture());

    Comment savedComment = commentCaptor.getValue();
    assertThat(savedComment.getContent()).isEqualTo("대댓글");
    assertThat(savedComment.getParentComment()).isEqualTo(mockParentComment);
    assertThat(mockPost.getCommentCount()).isEqualTo(6);
  }

  @Test
  @DisplayName("댓글 작성 - 실패 (대대댓글 시도)")
  void createComment_Fail_ReplyToReply() {
    // given
    // mockChildComment는 parentComment를 부모로 가짐 (즉, 1-depth 대댓글임)
    CommentRequest request = new CommentRequest(postId, "대대댓글", false, childCommentId);

    // Mocking
    when(postRepository.findByIdWithBoard(postId)).thenReturn(Optional.of(mockPost));
    when(userRepository.findById(userId)).thenReturn(Optional.of(mockUser));
    when(commentRepository.findById(childCommentId)).thenReturn(Optional.of(mockChildComment));

    // when & then
    CustomException exception = assertThrows(CustomException.class, () -> {
      postInteractionService.createComment(request, userId);
    });

    assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.ALREADY_CHILD_COMMENT);
    verify(commentRepository, never()).save(any(Comment.class));
  }

  @Test
  @DisplayName("댓글 수정 - 성공")
  void updateComment_Success() {
    // given
    CommentRequest request = new CommentRequest(null, "수정된 내용", false, null);

    // Mocking
    when(commentRepository.findById(parentCommentId)).thenReturn(Optional.of(mockParentComment));

    // when
    postInteractionService.updateComment(request, parentCommentId, userId);

    // then
    assertThat(mockParentComment.getContent()).isEqualTo("수정된 내용");
  }

  @Test
  @DisplayName("댓글 수정 - 실패 (작성자 불일치)")
  void updateComment_Fail_InvalidOwner() {
    // given
    CommentRequest request = new CommentRequest(null, "수정 시도", false, null);

    // Mocking
    when(commentRepository.findById(parentCommentId)).thenReturn(Optional.of(mockParentComment));

    // when & then
    CustomException exception = assertThrows(CustomException.class, () -> {
      // mockParentComment의 작성자는 'userId'인데, 'otherUserId'로 수정 시도
      postInteractionService.updateComment(request, parentCommentId, otherUserId);
    });

    assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.INVALID_COMMENT_OWNER);
  }

  @Test
  @DisplayName("댓글 삭제 - 성공 (작성자 본인, 자식 댓글 포함)")
  void deleteComment_Success_AsOwner_WithChildren() {
    // given
    mockPost.setCommentCount(3); // 부모 1 + 자식 1 + 기타 1

    // Mocking
    when(commentRepository.findById(parentCommentId)).thenReturn(Optional.of(mockParentComment));
    when(userRepository.findById(userId)).thenReturn(Optional.of(mockUser));
    when(postRepository.findById(postId)).thenReturn(Optional.of(mockPost));
    // 자식 댓글 1개 반환
    when(commentRepository.findByParentComment(mockParentComment)).thenReturn(List.of(mockChildComment));

    // when
    postInteractionService.deleteComment(parentCommentId, userId);

    // then
    verify(commentRepository).deleteAll(List.of(mockChildComment)); // 자식 일괄 삭제
    verify(commentRepository).delete(mockParentComment); // 부모 삭제

    // Count 검증 (3 - (1 + 1) = 1) (Integer)
    assertThat(mockPost.getCommentCount()).isEqualTo(1);
  }

  @Test
  @DisplayName("댓글 삭제 - 성공 (관리자, 자식 댓글 없음)")
  void deleteComment_Success_AsAdmin() {
    // given
    mockPost.setCommentCount(1); // 부모 댓글 1개 (Integer)

    // Mocking
    when(commentRepository.findById(parentCommentId)).thenReturn(Optional.of(mockParentComment));
    when(userRepository.findById(adminId)).thenReturn(Optional.of(mockAdmin)); // 관리자(PRESIDENT)
    when(postRepository.findById(postId)).thenReturn(Optional.of(mockPost));
    when(commentRepository.findByParentComment(mockParentComment)).thenReturn(Collections.emptyList()); // 자식 없음

    // when
    // mockParentComment의 작성자는 'userId'이지만 'adminId'로 삭제 시도
    postInteractionService.deleteComment(parentCommentId, adminId);

    // then
    verify(commentRepository, never()).deleteAll(any()); // 자식 삭제 호출 안 됨
    verify(commentRepository).delete(mockParentComment); // 부모 삭제

    // Count 검증 (1 - 1 = 0) (Integer)
    assertThat(mockPost.getCommentCount()).isEqualTo(0);
  }

  @Test
  @DisplayName("좋아요 토글 - 성공 (좋아요 추가)")
  void toggleLike_Success_AddLike() {
    // given
    when(postRepository.findByIdWithBoard(postId)).thenReturn(Optional.of(mockPost));
    when(userRepository.findById(userId)).thenReturn(Optional.of(mockUser));
    when(postLikeRepository.findByPostPostIdAndUserUserId(postId, userId)).thenReturn(Optional.empty());
    when(postLikeRepository.insertIgnore(any(UUID.class), eq(postId), eq(userId))).thenReturn(1);

    // when
    postInteractionService.toggleLike(postId, userId);

    // then
    InOrder inOrder = inOrder(postLikeRepository);
    inOrder.verify(postLikeRepository).acquirePostUserLikeToggleLock(postId, userId);
    inOrder.verify(postLikeRepository).findByPostPostIdAndUserUserId(postId, userId);
    inOrder.verify(postLikeRepository).insertIgnore(any(UUID.class), eq(postId), eq(userId));

    verify(postRepository).incrementLikeCount(postId);
    verify(postLikeRepository, never()).deleteByPostIdAndUserId(any(), any());
    verify(eventPublisher).publishEvent(any(ActivityEvent.class));
  }

  @Test
  @DisplayName("좋아요 토글 - 성공 (좋아요 취소)")
  void toggleLike_Success_RemoveLike() {
    // given
    PostLike existingLike = PostLike.builder().post(mockPost).user(mockUser).build();

    when(postRepository.findByIdWithBoard(postId)).thenReturn(Optional.of(mockPost));
    when(userRepository.findById(userId)).thenReturn(Optional.of(mockUser));
    when(postLikeRepository.findByPostPostIdAndUserUserId(postId, userId)).thenReturn(Optional.of(existingLike));
    when(postLikeRepository.deleteByPostIdAndUserId(postId, userId)).thenReturn(1);

    // when
    postInteractionService.toggleLike(postId, userId);

    // then
    InOrder inOrder = inOrder(postLikeRepository);
    inOrder.verify(postLikeRepository).acquirePostUserLikeToggleLock(postId, userId);
    inOrder.verify(postLikeRepository).findByPostPostIdAndUserUserId(postId, userId);
    inOrder.verify(postLikeRepository).deleteByPostIdAndUserId(postId, userId);

    verify(postRepository).decrementLikeCount(postId);
    verify(postLikeRepository, never()).insertIgnore(any(), any(), any());
    verify(eventPublisher, never()).publishEvent(any(ActivityEvent.class));
  }

  @Test
  @DisplayName("좋아요 토글 - 동시 추가 경합에서 insert가 무시되면 카운트 증가 없음")
  void toggleLike_ConcurrentInsertIgnored_DoesNotIncrementCount() {
    // given
    when(postRepository.findByIdWithBoard(postId)).thenReturn(Optional.of(mockPost));
    when(userRepository.findById(userId)).thenReturn(Optional.of(mockUser));
    when(postLikeRepository.findByPostPostIdAndUserUserId(postId, userId)).thenReturn(Optional.empty());
    when(postLikeRepository.insertIgnore(any(UUID.class), eq(postId), eq(userId))).thenReturn(0);

    // when
    postInteractionService.toggleLike(postId, userId);

    // then
    verify(postLikeRepository).acquirePostUserLikeToggleLock(postId, userId);
    verify(postRepository, never()).incrementLikeCount(any());
    verify(postRepository, never()).decrementLikeCount(any());
    verify(eventPublisher, never()).publishEvent(any(ActivityEvent.class));
  }

  @Test
  @DisplayName("좋아요 토글 - 동시 취소 경합에서 삭제된 행이 없으면 카운트 감소 없음")
  void toggleLike_ConcurrentDeleteMiss_DoesNotDecrementCount() {
    // given
    PostLike existingLike = PostLike.builder().post(mockPost).user(mockUser).build();

    when(postRepository.findByIdWithBoard(postId)).thenReturn(Optional.of(mockPost));
    when(userRepository.findById(userId)).thenReturn(Optional.of(mockUser));
    when(postLikeRepository.findByPostPostIdAndUserUserId(postId, userId)).thenReturn(Optional.of(existingLike));
    when(postLikeRepository.deleteByPostIdAndUserId(postId, userId)).thenReturn(0);

    // when
    postInteractionService.toggleLike(postId, userId);

    // then
    verify(postLikeRepository).acquirePostUserLikeToggleLock(postId, userId);
    verify(postRepository, never()).decrementLikeCount(any());
    verify(postRepository, never()).incrementLikeCount(any());
    verify(eventPublisher, never()).publishEvent(any(ActivityEvent.class));
  }

  @Test
  @DisplayName("북마크 토글 - 성공 (북마크 추가)")
  void toggleBookmark_Success_AddBookmark() {
    // given
    mockPost.setBookmarkCount(5); // (Integer)

    // Mocking
    when(postRepository.findById(postId)).thenReturn(Optional.of(mockPost));
    when(userRepository.findById(userId)).thenReturn(Optional.of(mockUser));
    when(postBookmarkRepository.findByPostPostIdAndUserUserId(postId, userId)).thenReturn(Optional.empty()); // 북마크 없음

    // when
    postInteractionService.toggleBookmark(postId, userId);

    // then
    verify(postBookmarkRepository).save(any(PostBookmark.class));
    verify(postBookmarkRepository, never()).delete(any());
    assertThat(mockPost.getBookmarkCount()).isEqualTo(6); // (Integer)
  }

  @Test
  @DisplayName("북마크 토글 - 성공 (북마크 취소)")
  void toggleBookmark_Success_RemoveBookmark() {
    // given
    mockPost.setBookmarkCount(5); // (Integer)
    PostBookmark existingBookmark = PostBookmark.builder().post(mockPost).user(mockUser).build();

    // Mocking
    when(postRepository.findById(postId)).thenReturn(Optional.of(mockPost));
    when(userRepository.findById(userId)).thenReturn(Optional.of(mockUser));
    when(postBookmarkRepository.findByPostPostIdAndUserUserId(postId, userId)).thenReturn(Optional.of(existingBookmark)); // 북마크 있음

    // when
    postInteractionService.toggleBookmark(postId, userId);

    // then
    verify(postBookmarkRepository, never()).save(any(PostBookmark.class));
    verify(postBookmarkRepository).delete(existingBookmark);
    assertThat(mockPost.getBookmarkCount()).isEqualTo(4); // (Integer)
  }

  @Test
  @DisplayName("아카이브 게시물 - 댓글 작성/수정/삭제, 좋아요, 북마크 모두 POST_NOT_FOUND 및 이벤트 미발행")
  void archivedPost_interactionsThrowPostNotFoundAndPublishNoEvents() {
    Board archiveBoard = Board.builder()
        .boardId(UUID.randomUUID())
        .boardName("아카이브")
        .boardType(BoardType.ARCHIVE)
        .build();
    Post archivedPost = Post.builder()
        .postId(postId)
        .board(archiveBoard)
        .title("아카이브 글")
        .build();
    Comment archivedComment = Comment.builder()
        .commentId(parentCommentId)
        .user(mockUser)
        .post(archivedPost)
        .build();
    CommentRequest request = new CommentRequest(postId, "내용", false, null);

    when(postRepository.findByIdWithBoard(postId)).thenReturn(Optional.of(archivedPost));
    when(postRepository.findById(postId)).thenReturn(Optional.of(archivedPost));
    when(commentRepository.findById(parentCommentId)).thenReturn(Optional.of(archivedComment));

    assertThat(assertThrows(CustomException.class,
        () -> postInteractionService.createComment(request, userId)).getErrorCode())
        .isEqualTo(ErrorCode.POST_NOT_FOUND);
    assertThat(assertThrows(CustomException.class,
        () -> postInteractionService.updateComment(request, parentCommentId, userId)).getErrorCode())
        .isEqualTo(ErrorCode.POST_NOT_FOUND);
    assertThat(assertThrows(CustomException.class,
        () -> postInteractionService.deleteComment(parentCommentId, otherUserId)).getErrorCode())
        .isEqualTo(ErrorCode.POST_NOT_FOUND);
    assertThat(assertThrows(CustomException.class,
        () -> postInteractionService.toggleLike(postId, userId)).getErrorCode())
        .isEqualTo(ErrorCode.POST_NOT_FOUND);
    assertThat(assertThrows(CustomException.class,
        () -> postInteractionService.toggleBookmark(postId, userId)).getErrorCode())
        .isEqualTo(ErrorCode.POST_NOT_FOUND);

    verify(commentRepository, never()).save(any(Comment.class));
    verify(commentRepository, never()).delete(any(Comment.class));
    verify(postLikeRepository, never()).insertIgnore(any(), any(), any());
    verify(postBookmarkRepository, never()).save(any(PostBookmark.class));
    verify(eventPublisher, never()).publishEvent(any(ActivityEvent.class));
  }
}