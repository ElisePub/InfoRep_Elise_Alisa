package local.epul4a.fotosharing.dto;

import java.time.Instant;
import local.epul4a.fotosharing.domain.PermissionLevel;

/** Partage d'une photo avec un utilisateur (un seul par couple photo / utilisateur). */
public record PartageDto(
        Long id,
        Long photoId,
        Long userId,
        PermissionLevel permissionLevel,
        Instant createdAt) {
}
