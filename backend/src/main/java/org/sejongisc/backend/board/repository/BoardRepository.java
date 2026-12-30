package org.sejongisc.backend.board.repository;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.sejongisc.backend.board.entity.Board;
import org.sejongisc.backend.board.entity.BoardType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BoardRepository extends JpaRepository<Board, UUID> {

  List<Board> findAllByParentBoardIsNullAndBoardType(BoardType boardType);

  List<Board> findAllByParentBoardIsNotNullAndBoardType(BoardType boardType);

  Optional<Board> findByBoardType(BoardType boardType);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select b from Board b where b.boardId = :boardId")
  Optional<Board> findByIdForUpdate(@Param("boardId") UUID boardId);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select b from Board b where b.parentBoard.boardId = :parentBoardId order by b.boardId asc")
  List<Board> findAllByParentBoardIdForUpdate(@Param("parentBoardId") UUID parentBoardId);

  boolean existsByParentBoard_BoardIdAndBoardTypeAndBoardNameIgnoreCase(
      UUID parentBoardId, BoardType boardType, String boardName);

  boolean existsByParentBoard_BoardIdAndBoardTypeAndBoardNameIgnoreCaseAndBoardIdNot(
      UUID parentBoardId, BoardType boardType, String boardName, UUID boardId);

  Optional<Board> findFirstByParentBoard_BoardIdAndBoardTypeAndBoardNameIgnoreCase(
      UUID parentBoardId, BoardType boardType, String boardName);

}
