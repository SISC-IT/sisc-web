package org.sejongisc.backend.admin.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.sejongisc.backend.admin.dto.ArchiveRestoreRequest;
import org.sejongisc.backend.admin.dto.ArchiveRestoreResponse;
import org.sejongisc.backend.admin.dto.BoardRenameRequest;
import org.sejongisc.backend.admin.service.AdminBoardService;
import org.sejongisc.backend.board.dto.BoardRequest;
import org.sejongisc.backend.common.auth.dto.CustomUserDetails;
import org.sejongisc.backend.common.auth.jwt.JwtUtils;
import org.sejongisc.backend.common.config.UploadResourceConfig;
import org.sejongisc.backend.common.exception.controller.GlobalExceptionHandler;
import org.sejongisc.backend.user.entity.Role;
import org.sejongisc.backend.user.entity.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.mapping.JpaMetamodelMappingContext;
import org.springframework.http.MediaType;
import org.springframework.security.access.hierarchicalroles.RoleHierarchy;
import org.springframework.security.access.hierarchicalroles.RoleHierarchyImpl;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(
    controllers = AdminBoardController.class,
    excludeFilters = @ComponentScan.Filter(
        type = FilterType.ASSIGNABLE_TYPE,
        classes = UploadResourceConfig.class
    ),
    properties = {
        "spring.security.user.name=test",
        "spring.security.user.password=test"
    }
)
@Import({AdminBoardControllerTest.MethodSecurityTestConfig.class, GlobalExceptionHandler.class})
class AdminBoardControllerTest {

  @Autowired
  private MockMvc mockMvc;
  @Autowired
  private ObjectMapper objectMapper;

  @MockitoBean
  private AdminBoardService adminBoardService;
  @MockitoBean
  private JwtUtils jwtUtils;
  @MockitoBean
  private JpaMetamodelMappingContext jpaMetamodelMappingContext;
  @MockitoBean
  private AuditorAware<String> auditorAware;

  @TestConfiguration
  @EnableMethodSecurity
  static class MethodSecurityTestConfig {
    @Bean
    RoleHierarchy roleHierarchy() {
      return RoleHierarchyImpl.withDefaultRolePrefix()
          .role(Role.SYSTEM_ADMIN.name()).implies(Role.PRESIDENT.name())
          .role(Role.PRESIDENT.name()).implies(Role.VICE_PRESIDENT.name())
          .role(Role.VICE_PRESIDENT.name()).implies(Role.TEAM_LEADER.name())
          .role(Role.TEAM_LEADER.name()).implies(Role.TEAM_MEMBER.name())
          .build();
    }

    @Bean
    SecurityFilterChain testSecurityFilterChain(HttpSecurity http) throws Exception {
      return http
          .csrf(AbstractHttpConfigurer::disable)
          .authorizeHttpRequests(auth -> auth.anyRequest().authenticated())
          .build();
    }
  }

  private Authentication authFor(Role role, UUID userId) {
    User user = User.builder()
        .userId(userId)
        .name("tester")
        .email("test@example.com")
        .role(role)
        .build();
    return new UsernamePasswordAuthenticationToken(
        new CustomUserDetails(user),
        "",
        List.of(new SimpleGrantedAuthority("ROLE_" + role.name()))
    );
  }

  @ParameterizedTest
  @EnumSource(value = Role.class, names = {"PRESIDENT", "VICE_PRESIDENT", "TEAM_LEADER", "TEAM_MEMBER"})
  @DisplayName("비-시스템관리자 역할은 관리자 게시판 API 접근 시 403 ACCESS_DENIED")
  void nonSystemAdmin_isForbidden(Role role) throws Exception {
    UUID boardId = UUID.randomUUID();
    Authentication auth = authFor(role, UUID.randomUUID());

    mockMvc.perform(patch("/api/admin/board/{boardId}", boardId)
            .with(authentication(auth))
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(new BoardRenameRequest("새이름"))))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.errorCode").value("ACCESS_DENIED"));

    mockMvc.perform(get("/api/admin/board/archive/posts")
            .with(authentication(auth)))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.errorCode").value("ACCESS_DENIED"));
  }

  @Test
  @DisplayName("SYSTEM_ADMIN은 모든 관리자 게시판 API 호출 성공")
  void systemAdmin_allEndpoints_succeed() throws Exception {
    UUID adminId = UUID.randomUUID();
    UUID boardId = UUID.randomUUID();
    UUID postId = UUID.randomUUID();
    Authentication adminAuth = authFor(Role.SYSTEM_ADMIN, adminId);

    when(adminBoardService.getArchivedPosts(any(Pageable.class))).thenReturn(Page.empty());
    when(adminBoardService.restoreArchivedPostsByBoard(boardId))
        .thenReturn(new ArchiveRestoreResponse(boardId, 2));

    mockMvc.perform(post("/api/admin/board")
            .with(authentication(adminAuth))
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(BoardRequest.builder().boardName("리서치").build())))
        .andExpect(status().isOk());
    verify(adminBoardService).createBoard(any(BoardRequest.class), eq(adminId));

    mockMvc.perform(patch("/api/admin/board/{boardId}", boardId)
            .with(authentication(adminAuth))
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(new BoardRenameRequest("새이름"))))
        .andExpect(status().isNoContent());
    verify(adminBoardService).renameBoard(eq(boardId), any(BoardRenameRequest.class));

    mockMvc.perform(delete("/api/admin/board/{boardId}", boardId)
            .with(authentication(adminAuth)))
        .andExpect(status().isOk());
    verify(adminBoardService).deleteBoard(boardId);

    mockMvc.perform(get("/api/admin/board/archive/posts")
            .with(authentication(adminAuth)))
        .andExpect(status().isOk());

    mockMvc.perform(post("/api/admin/board/archive/posts/{postId}/restore", postId)
            .with(authentication(adminAuth)))
        .andExpect(status().isNoContent());
    verify(adminBoardService).restoreArchivedPost(postId);

    mockMvc.perform(post("/api/admin/board/archive/restore")
            .with(authentication(adminAuth))
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(new ArchiveRestoreRequest(boardId))))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.targetBoardId").value(boardId.toString()))
        .andExpect(jsonPath("$.restoredCount").value(2));

    mockMvc.perform(delete("/api/admin/board/archive/posts/{postId}", postId)
            .with(authentication(adminAuth)))
        .andExpect(status().isNoContent());
    verify(adminBoardService).permanentlyDeleteArchivedPost(postId);
  }

  @Test
  @DisplayName("요청 검증 실패(@NotBlank/@NotNull) 시 400 INVALID_INPUT_VALUE")
  void validationFailures_returnBadRequest() throws Exception {
    Authentication adminAuth = authFor(Role.SYSTEM_ADMIN, UUID.randomUUID());

    mockMvc.perform(post("/api/admin/board")
            .with(authentication(adminAuth))
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(BoardRequest.builder().boardName("   ").build())))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errorCode").value("INVALID_INPUT_VALUE"));

    mockMvc.perform(patch("/api/admin/board/{boardId}", UUID.randomUUID())
            .with(authentication(adminAuth))
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(new BoardRenameRequest(""))))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errorCode").value("INVALID_INPUT_VALUE"));

    mockMvc.perform(post("/api/admin/board/archive/restore")
            .with(authentication(adminAuth))
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(new ArchiveRestoreRequest(null))))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errorCode").value("INVALID_INPUT_VALUE"));
  }
}
