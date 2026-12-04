package local.epul4a.fotosharing.exception;

/**
 * Règle métier non respectée (photo introuvable, titre trop long…).
 * Le message est destiné à l'utilisateur : les contrôleurs l'affichent tel quel.
 */
public class PhotoBusinessException extends RuntimeException {
    public PhotoBusinessException(String message) {
        super(message);
    }
}
