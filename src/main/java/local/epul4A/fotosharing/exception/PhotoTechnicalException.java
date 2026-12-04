package local.epul4a.fotosharing.exception;

/**
 * Erreur technique interne lors d'une opération sur une photo.
 * Le message interne n'est pas destiné directement aux utilisateurs.
 */
public class PhotoTechnicalException extends RuntimeException {
    public PhotoTechnicalException(String message) {
        super(message);
    }

    public PhotoTechnicalException(String message, Throwable cause) {
        super(message, cause);
    }
}

