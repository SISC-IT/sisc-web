package org.sejongisc.backend.publicweb.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.sejongisc.backend.board.entity.Board;
import org.sejongisc.backend.board.entity.BoardType;
import org.sejongisc.backend.board.entity.Post;
import org.sejongisc.backend.board.repository.PostRepository;
import org.sejongisc.backend.common.exception.CustomException;
import org.sejongisc.backend.common.exception.ErrorCode;
import org.sejongisc.backend.publicweb.dto.PublicPostMetadataRequest;
import org.sejongisc.backend.publicweb.dto.PublicPostMetadataResponse;

@ExtendWith(MockitoExtension.class)
class PublicPostMetadataServiceTest {

  @InjectMocks
  private PublicPostMetadataService publicPostMetadataService;

  @Mock
  private PostRepository postRepository;
  @Mock
  private PdfThumbnailService pdfThumbnailService;

  @Test
  @DisplayName("아카이브 게시물 공개 메타데이터 수정 시 POST_NOT_FOUND를 던지고 상태를 변경하지 않는다")
  void updatePublicMetadata_archivedPost_throwsNotFound() {
    UUID postId = UUID.randomUUID();
    Board archiveBoard = Board.builder()
        .boardId(UUID.randomUUID())
        .boardName("아카이브")
        .boardType(BoardType.ARCHIVE)
        .build();
    Post archivedPost = Post.builder()
        .postId(postId)
        .board(archiveBoard)
        .publicVisible(false)
        .build();

    when(postRepository.findById(postId)).thenReturn(Optional.of(archivedPost));

    CustomException ex = assertThrows(CustomException.class,
        () -> publicPostMetadataService.updatePublicMetadata(
            postId, new PublicPostMetadataRequest(true, null)));

    assertThat(ex.getErrorCode()).isEqualTo(ErrorCode.POST_NOT_FOUND);
    assertThat(archivedPost.isPublicVisible()).isFalse();
    assertThat(archivedPost.getPublicPublishedAt()).isNull();
    verifyNoInteractions(pdfThumbnailService);
  }

  @Test
  @DisplayName("일반 게시물 공개 전환 시 공개 시각을 채우고 썸네일을 생성한다")
  void updatePublicMetadata_normalPost_updatesVisibilityAndThumbnail() {
    UUID postId = UUID.randomUUID();
    Board normalBoard = Board.builder()
        .boardId(UUID.randomUUID())
        .boardName("리서치")
        .boardType(BoardType.NORMAL)
        .build();
    Post post = Post.builder()
        .postId(postId)
        .board(normalBoard)
        .publicVisible(false)
        .build();

    when(postRepository.findById(postId)).thenReturn(Optional.of(post));
    when(pdfThumbnailService.findThumbnail(postId)).thenReturn(Optional.empty());

    PublicPostMetadataResponse response = publicPostMetadataService.updatePublicMetadata(
        postId, new PublicPostMetadataRequest(true, null));

    assertThat(response.id()).isEqualTo(postId);
    assertThat(response.publicVisible()).isTrue();
    assertThat(response.publicPublishedAt()).isNotNull();
    assertThat(response.thumbnailUrl()).isNull();
    verify(pdfThumbnailService).ensureThumbnail(post);
  }
}
