package org.sejongisc.backend.admin.dto;

import java.time.LocalDateTime;
import java.util.UUID;
import org.sejongisc.backend.board.entity.Post;

public record ArchivedPostResponse(
    UUID postId,
    String title,
    String authorName,
    boolean anonymous,
    UUID archivedFromParentBoardId,
    String archivedFromParentBoardName,
    String archivedFromBoardName,
    LocalDateTime createdDate,
    LocalDateTime updatedDate
) {
  public static ArchivedPostResponse from(Post post) {
    String authorName = post.isAnonymous()
        ? "익명"
        : (post.getUser() != null ? post.getUser().getName() : null);
    return new ArchivedPostResponse(
        post.getPostId(),
        post.getTitle(),
        authorName,
        post.isAnonymous(),
        post.getArchivedFromParentBoardId(),
        post.getArchivedFromParentBoardName(),
        post.getArchivedFromBoardName(),
        post.getCreatedDate(),
        post.getUpdatedDate()
    );
  }
}
