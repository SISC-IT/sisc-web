package org.sejongisc.backend.admin.dto;

import java.util.UUID;

public record ArchiveRestoreResponse(
    UUID targetBoardId,
    int restoredCount
) {
}
