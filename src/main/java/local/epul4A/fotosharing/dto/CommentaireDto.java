package local.epul4a.fotosharing.dto;

import java.time.Instant;

/** Commentaire laissé sur une photo. */
public record CommentaireDto(
        Long id,
        String text,
        Long photoId,
        Long authorId,
        Instant createdAt) {
}
