package local.epul4a.fotosharing.dto;

import java.time.Instant;

/** Album d'un utilisateur. */
public record AlbumDto(
        Long id,
        String name,
        String description,
        Long ownerId,
        Instant createdAt) {
}
