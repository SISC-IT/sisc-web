package org.sejongisc.backend.admin.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record BoardRenameRequest(
    @NotBlank(message = "게시판 이름은 필수입니다.")
    @Size(max = 50, message = "게시판 이름은 50자 이하로 입력해주세요.")
    @Schema(description = "변경할 게시판 이름")
    String boardName
) {
}
