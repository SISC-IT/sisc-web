package org.sejongisc.backend.board.repository;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.sejongisc.backend.board.entity.Board;
import org.sejongisc.backend.board.entity.Post;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PostRepository extends JpaRepository<Post, UUID> {

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select p from Post p where p.postId = :postId")
  Optional<Post> findByIdForUpdate(@Param("postId") UUID postId);

  @Query("SELECT p FROM Post p LEFT JOIN FETCH p.board WHERE p.postId = :postId")
  Optional<Post> findByIdWithBoard(@Param("postId") UUID postId);

  Optional<Post> findByPostIdAndPublicVisibleTrue(UUID postId);

  Page<Post> findByTitleContainingIgnoreCaseOrContentContainingIgnoreCase(
      String titleKeyword, String contentKeyword, Pageable pageable);

  @Query(
      value = """
      select p
      from Post p
      join fetch p.board
      left join fetch p.user
      where p.board = :board
      """,
      countQuery = """
      select count(p)
      from Post p
      where p.board = :board
      """
  )
  Page<Post> findAllByBoard(@Param("board") Board board, Pageable pageable);

  @Query("SELECT p FROM Post p WHERE p.board = :board AND (" +
         "LOWER(p.title) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
         "LOWER(p.content) LIKE LOWER(CONCAT('%', :keyword, '%')))")
  Page<Post> searchByBoardAndKeyword(
      @Param("board") Board board,
      @Param("keyword") String keyword,
      Pageable pageable);

  @Query(
      value = """
      select p
      from Post p
      where p.publicVisible = true
        and (
          :keyword is null
          or :keyword = ''
          or lower(p.title) like lower(concat('%', :keyword, '%'))
          or lower(coalesce(p.contentText, p.content, '')) like lower(concat('%', :keyword, '%'))
        )
      order by coalesce(p.publicPublishedAt, p.createdDate) desc
      """,
      countQuery = """
      select count(p)
      from Post p
      where p.publicVisible = true
        and (
          :keyword is null
          or :keyword = ''
          or lower(p.title) like lower(concat('%', :keyword, '%'))
          or lower(coalesce(p.contentText, p.content, '')) like lower(concat('%', :keyword, '%'))
        )
      """
  )
  Page<Post> findPublicPosts(
      @Param("keyword") String keyword,
      Pageable pageable
  );

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query("""
      update Post p
      set p.likeCount = p.likeCount + 1
      where p.postId = :postId
      """)
  int incrementLikeCount(@Param("postId") UUID postId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query("""
      update Post p
      set p.likeCount = case
          when p.likeCount > 0 then p.likeCount - 1
          else 0
      end
      where p.postId = :postId
      """)
  int decrementLikeCount(@Param("postId") UUID postId);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query("""
      update Post p
      set p.board = :archiveBoard,
          p.archivedFromParentBoardId = :parentBoardId,
          p.archivedFromParentBoardName = :parentBoardName,
          p.archivedFromBoardName = :boardName,
          p.publicVisible = false,
          p.publicPublishedAt = null
      where p.board.boardId = :sourceBoardId
      """)
  int movePostsToArchive(
      @Param("sourceBoardId") UUID sourceBoardId,
      @Param("archiveBoard") Board archiveBoard,
      @Param("parentBoardId") UUID parentBoardId,
      @Param("parentBoardName") String parentBoardName,
      @Param("boardName") String boardName);

  @Modifying(flushAutomatically = true, clearAutomatically = true)
  @Query("""
      update Post p
      set p.board = :targetBoard,
          p.archivedFromParentBoardId = null,
          p.archivedFromParentBoardName = null,
          p.archivedFromBoardName = null
      where p.board.boardId = :archiveBoardId
        and p.archivedFromParentBoardId = :parentBoardId
        and lower(p.archivedFromBoardName) = lower(:boardName)
      """)
  int restoreArchivedPosts(
      @Param("archiveBoardId") UUID archiveBoardId,
      @Param("targetBoard") Board targetBoard,
      @Param("parentBoardId") UUID parentBoardId,
      @Param("boardName") String boardName);

}
