package org.sejongisc.backend.board.service;

import java.util.List;
import java.util.UUID;
import org.sejongisc.backend.board.dto.BoardResponse;
import org.sejongisc.backend.board.dto.PostRequest;
import org.sejongisc.backend.board.dto.PostResponse;
import org.sejongisc.backend.board.dto.RichPostRequest;
import org.springframework.data.domain.Page;

public interface PostService {

  // 게시물 작성
  void savePost(PostRequest request, UUID userId);

  // 리치 에디터 게시물 작성
  void saveRichPost(RichPostRequest request, UUID userId);

  // 게시물 수정
  void updatePost(PostRequest request, UUID postId, UUID userId);

  // 리치 에디터 게시물 수정
  void updateRichPost(RichPostRequest request, UUID postId, UUID userId);

  // 게시물 삭제
  void deletePost(UUID postId, UUID userId);

  // 관리자 게시물 강제 삭제 (게시판 삭제 시 사용)
  void deletePostByAdmin(UUID postId);

  // 게시물 조회
  Page<PostResponse> getPosts(UUID boardId, UUID userId, int pageNumber, int pageSize);

  // 게시물 검색
  Page<PostResponse> searchPosts(UUID boardId, UUID userId, String keyword, int pageNumber, int pageSize);

  // 게시물 상세 조회
  PostResponse getPostDetail(UUID postId, UUID userId, int pageNumber, int pageSize);

  // 부모 게시판 목록 조회
  List<BoardResponse> getParentBoards();

  // 하위 게시판 목록 조회
  List<BoardResponse> getChildBoards();
}
