package org.sejongisc.backend.board.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@ToString
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Builder
public class BoardRequest {

  @NotBlank(message = "게시판 이름은 필수입니다.")
  @Size(max = 50, message = "게시판 이름은 50자 이하로 입력해주세요.")
  @Schema(description = "게시판 이름")
  private String boardName;

  @Schema(description = "상위 게시판 ID (없으면 null)")
  private UUID parentBoardId;
}
