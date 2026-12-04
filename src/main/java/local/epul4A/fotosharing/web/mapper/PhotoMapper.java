package local.epul4a.fotosharing.mapper;

import local.epul4a.fotosharing.dto.PhotoDto;
import local.epul4a.fotosharing.model.Photo;
import org.springframework.stereotype.Component;

@Component
public class PhotoMapper {
    public PhotoDto domainToDto(Photo photo) {
        if (photo == null) {
            return null;
        }
        return new PhotoDto(
                photo.id(), photo.title(), photo.description(), photo.originalFilename(),
                photo.contentType(), photo.sizeBytes(), photo.visibility(), photo.ownerId(),
                photo.hasThumbnail(), photo.createdAt());
    }
}

