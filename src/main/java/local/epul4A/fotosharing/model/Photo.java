package local.epul4a.fotosharing.model;

import java.time.Instant;

import local.epul4a.fotosharing.domain.Visibility;

public record Photo(
        Long id,
        String title,
        String description,
        String originalFilename,
        String storageFilename,
        String thumbnailFilename,
        String contentType,
        long sizeBytes,
        Visibility visibility,
        Long ownerId,
        Instant createdAt) {

    public boolean hasThumbnail() {
        return thumbnailFilename != null && !thumbnailFilename.isBlank();
    }
}

