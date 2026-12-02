/** Erreur dont le message est destiné à l'utilisateur (type refusé, doublon…
 ). */
public class StorageException extends RuntimeException {
    public StorageException(String message) { super(message); }
    public StorageException(String message, Throwable cause) { super(message,
            cause); }
}
package local.epul4a.uploaddemo.service;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;
/** Image introuvable : Spring répond par une erreur HTTP 404. */
@ResponseStatus(HttpStatus.NOT_FOUND)
public class ImageNotFoundException extends RuntimeException {
    public ImageNotFoundException(String filename) {
        super("Image introuvable : " + filename);
    }
}