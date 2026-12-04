package local.epul4a.fotosharing.service;

/** Partage refusé ; le message est destiné à l'utilisateur (photo introuvable, utilisateur inconnu…). */
public class SharingException extends RuntimeException {
    public SharingException(String message) {
        super(message);
    }
}
