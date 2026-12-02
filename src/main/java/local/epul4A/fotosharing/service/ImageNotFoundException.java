package local.epul4a.fotosharing.service;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/** Image introuvable : Spring répond par une erreur HTTP 404. */
@ResponseStatus(HttpStatus.NOT_FOUND)
public class ImageNotFoundException extends RuntimeException {
    public ImageNotFoundException(String filename) {
        super("Image introuvable : " + filename);
    }
}
