package org.sejongisc.backend.admin.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record ArchiveRestoreRequest(
    @NotNull(message = "복원 대상 하위 게시판 ID는 필수입니다.")
    @Schema(description = "복원 대상 하위 게시판 ID")
    UUID targetBoardId
) {
}
