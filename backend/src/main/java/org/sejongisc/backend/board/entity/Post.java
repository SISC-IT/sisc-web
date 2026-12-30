package org.sejongisc.backend.board.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Version;
import java.time.LocalDateTime;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.sejongisc.backend.common.entity.postgres.BasePostgresEntity;
import org.sejongisc.backend.user.entity.User;

@Entity
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class Post extends BasePostgresEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  @Column(nullable = false, updatable = false)
  private UUID postId;

  // 작성자
  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "user_id")
  private User user;

  // 게시판 타입
  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "board_id")
  private Board board;

  // 제목
  @Column(nullable = false)
  private String title;

  // 내용
  @Column(columnDefinition = "TEXT", nullable = false)
  private String content;

  @Builder.Default
  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 30)
  private PostContentFormat contentFormat = PostContentFormat.PLAIN_TEXT;

  @Column(columnDefinition = "TEXT")
  private String contentJson;

  @Column(columnDefinition = "TEXT")
  private String contentHtml;

  @Column(columnDefinition = "TEXT")
  private String contentText;

  @Builder.Default
  @Column(nullable = false, columnDefinition = "boolean default false")
  private boolean anonymous = false;

  @Builder.Default
  @Column(name = "public_visible", nullable = false, columnDefinition = "boolean default false")
  private boolean publicVisible = false;

  @Column(name = "public_published_at")
  private LocalDateTime publicPublishedAt;

  // 북마크 수
  @Builder.Default
  private Integer bookmarkCount = 0;

  // 좋아요 수
  @Builder.Default
  private Integer likeCount = 0;

  // 댓글 수
  @Builder.Default
  private Integer commentCount = 0;

  @Column(name = "archived_from_parent_board_id")
  private UUID archivedFromParentBoardId;

  @Column(name = "archived_from_parent_board_name", length = 100)
  private String archivedFromParentBoardName;

  @Column(name = "archived_from_board_name", length = 100)
  private String archivedFromBoardName;

  @Version
  private Long version;

  @PrePersist
  void prePersist() {
    if (contentFormat == null) {
      contentFormat = PostContentFormat.PLAIN_TEXT;
    }
    if (contentText == null) {
      contentText = content;
    }
  }

  public void restoreTo(Board targetBoard) {
    this.board = targetBoard;
    this.archivedFromParentBoardId = null;
    this.archivedFromParentBoardName = null;
    this.archivedFromBoardName = null;
  }
}
