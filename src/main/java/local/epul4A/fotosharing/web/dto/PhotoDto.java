package local.epul4a.fotosharing.dto;

import java.time.Instant;
import local.epul4a.fotosharing.domain.Visibility;

/** Photo exposée à l'extérieur : les noms de fichiers sur disque (storage/thumbnail) restent internes. */
public record PhotoDto(
        Long id,
        String title,
        String description,
        String originalFilename,
        String contentType,
        long sizeBytes,
        Visibility visibility,
        Long ownerId,
        boolean hasThumbnail,
        Instant createdAt) {
}
