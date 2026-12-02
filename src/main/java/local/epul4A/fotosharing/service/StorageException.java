package local.epul4a.fotosharing.service;

/** Erreur dont le message est destiné à l'utilisateur (type refusé, doublon…). */
public class StorageException extends RuntimeException {

    public StorageException(String message) {
        super(message);
    }

    public StorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
