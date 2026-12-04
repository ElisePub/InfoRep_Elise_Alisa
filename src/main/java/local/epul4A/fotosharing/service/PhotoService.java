package local.epul4a.fotosharing.service;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import local.epul4a.fotosharing.domain.Visibility;
import local.epul4a.fotosharing.exception.PhotoBusinessException;
import local.epul4a.fotosharing.exception.PhotoTechnicalException;
import local.epul4a.fotosharing.model.IdentifiantCommentaire;
import local.epul4a.fotosharing.model.IdentifiantPhoto;
import local.epul4a.fotosharing.model.ImageInfo;
import local.epul4a.fotosharing.model.PageResult;
import local.epul4a.fotosharing.model.Photo;
import local.epul4a.fotosharing.repository.PhotoDao;
import org.springframework.core.io.Resource;
import org.springframework.dao.DataAccessException;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * Règles métier des photos et de leurs commentaires : validation, puis coordination
 * de la base (PhotoDao) et des fichiers sur disque (FilesStorageService).
 * Les contrôleurs n'ont qu'un appel à faire et affichent le message des PhotoBusinessException.
 */
@Service
public class PhotoService {
    /** Borne haute de la taille de page, pour qu'un client ne demande pas toute la galerie d'un coup. */
    private static final int MAX_PAGE_SIZE = 50;
    /** Longueur maximale du titre (colonne photo.title VARCHAR(100)). */
    private static final int MAX_TITLE_LENGTH = 100;
    /**
     * Longueur maximale de la description et d'un commentaire. La colonne TEXT accepte 65 535 octets,
     * soit environ 16 000 caractères en utf8mb4 (4 octets max par caractère) : 2 000 reste en dessous.
     */
    private static final int MAX_TEXT_LENGTH = 2000;

    private final PhotoDao photoDao;
    private final FilesStorageService storage;

    public PhotoService(PhotoDao photoDao, FilesStorageService storage) {
        this.photoDao = photoDao;
        this.storage = storage;
    }

    // ---------------------------------------------------------------- Photos

    /**
     * Une page de la galerie (page commence à 0 ; size est ramenée entre 1 et 50).
     * Les images présentes sur le disque mais absentes de la base y sont ajoutées au passage ;
     * si MariaDB est indisponible, la galerie est quand même renvoyée.
     */
    public PageResult<ImageInfo> listerImages(int page, int size) {
        List<ImageInfo> images = storage.list();
        try {
            for (ImageInfo image : images) {
                String name = image.name();
                photoDao.ajouterPhoto(name, name, name, contentType(name), image.sizeBytes());
            }
        } catch (DataAccessException ignored) {
            // La galerie reste disponible même si MariaDB est momentanément indisponible.
        }
        int safeSize = Math.min(Math.max(1, size), MAX_PAGE_SIZE);
        return PageResult.of(images, page, safeSize);
    }

    /**
     * Métadonnées de la photo, lues en base (titre, description, visibilité…).
     *
     * @throws PhotoBusinessException la photo n'est pas en base
     */
    public Photo recupererPhoto(String storageFilename)
            throws PhotoBusinessException, PhotoTechnicalException {
        try {
            Photo photo = photoDao.recupererPhotoParNomFichier(storageFilename);
            if (photo == null) {
                throw new PhotoBusinessException("Image introuvable : " + storageFilename);
            }
            return photo;
        } catch (DataAccessException e) {
            throw new PhotoTechnicalException("Erreur technique lors de la lecture de la photo.", e);
        }
    }

    /** Contenu du fichier image (ImageNotFoundException → 404 s'il n'existe pas). */
    public Resource chargerFichier(String storageFilename) {
        return storage.load(storageFilename);
    }

    /** Type MIME du fichier, déduit de son extension. */
    public MediaType typeDeContenu(String storageFilename) {
        return storage.contentType(storageFilename);
    }

    /**
     * Enregistre le fichier sur le disque puis la photo en base, et renvoie le nom de stockage.
     * Si l'enregistrement en base échoue, le fichier est supprimé pour ne pas laisser d'orphelin.
     *
     * @throws StorageException    fichier refusé (type, taille, doublon…)
     * @throws DataAccessException erreur de la base
     */
    public String enregistrerPhoto(MultipartFile file)
            throws PhotoTechnicalException {
        String name = storage.save(file);
        try {
            photoDao.ajouterPhoto(name, file.getOriginalFilename(), name, contentType(name), file.getSize());
        } catch (DataAccessException e) {
            storage.delete(name);
            throw new PhotoTechnicalException("Erreur technique lors de l'enregistrement de la photo en base.", e);
        }
        return name;
    }

    /**
     * Modifie le titre, la description et/ou la visibilité ; un champ null ou vide n'est pas modifié.
     * Toutes les valeurs sont vérifiées avant l'écriture : en cas d'erreur, rien n'est modifié.
     *
     * @throws PhotoBusinessException rien à modifier, valeur invalide ou photo introuvable
     */
    public void modifierPhoto(String storageFilename, String title, String description, String visibility)
            throws PhotoBusinessException, PhotoTechnicalException {
        String newTitle = blankToNull(title);
        String newDescription = blankToNull(description);
        String visibilityValue = blankToNull(visibility);

        if (newTitle == null && newDescription == null && visibilityValue == null) {
            throw new PhotoBusinessException("Aucune modification demandée.");
        }
        if (newTitle != null && newTitle.length() > MAX_TITLE_LENGTH) {
            throw new PhotoBusinessException("Le titre ne doit pas dépasser " + MAX_TITLE_LENGTH + " caractères.");
        }
        if (newDescription != null && newDescription.length() > MAX_TEXT_LENGTH) {
            throw new PhotoBusinessException("La description ne doit pas dépasser " + MAX_TEXT_LENGTH + " caractères.");
        }
        Visibility newVisibility = visibilityValue == null ? null : parseVisibility(visibilityValue);

        try {
            if (!photoDao.modifierPhoto(storageFilename, newTitle, newDescription, newVisibility)) {
                throw new PhotoBusinessException("Image introuvable : " + storageFilename);
            }
        } catch (DataAccessException e) {
            throw new PhotoTechnicalException("Erreur technique lors de la modification de la photo.", e);
        }
    }

    /**
     * Supprime la photo en base, puis son fichier et sa miniature sur le disque.
     * La base passe en premier : si elle échoue (DataAccessException), rien n'est supprimé.
     *
     * @throws PhotoBusinessException la photo n'existe ni en base ni sur le disque
     */
    public void supprimerPhoto(String storageFilename)
            throws PhotoBusinessException, PhotoTechnicalException {
        try {
            Photo photo = photoDao.recupererPhotoParNomFichier(storageFilename);
            boolean supprimeeEnBase = photo != null
                    && photoDao.supprimerPhoto(new IdentifiantPhoto(photo.id()));

            boolean supprimeeSurDisque = storage.delete(storageFilename);
            if (photo != null && photo.hasThumbnail()) {
                storage.delete(photo.thumbnailFilename());
            }
            if (!supprimeeEnBase && !supprimeeSurDisque) {
                throw new PhotoBusinessException("Image introuvable : " + storageFilename);
            }
        } catch (DataAccessException e) {
            throw new PhotoTechnicalException("Erreur technique lors de la suppression de la photo.", e);
        }
    }

    // ----------------------------------------------------------- Commentaires

    /**
     * Ajoute un commentaire (auteur : utilisateur demo tant qu'il n'y a pas de connexion).
     *
     * @throws PhotoBusinessException commentaire vide ou trop long, ou photo introuvable
     */
    public void ajouterCommentaire(String storageFilename, String commentaire)
            throws PhotoBusinessException, PhotoTechnicalException {
        String text = blankToNull(commentaire);
        if (text == null) {
            throw new PhotoBusinessException("Le commentaire est vide.");
        }
        if (text.length() > MAX_TEXT_LENGTH) {
            throw new PhotoBusinessException("Le commentaire ne doit pas dépasser " + MAX_TEXT_LENGTH + " caractères.");
        }

        try {
            Photo photo = photoDao.recupererPhotoParNomFichier(storageFilename);
            if (photo == null) {
                throw new PhotoBusinessException("Image introuvable : " + storageFilename);
            }
            photoDao.ajouterCommentaire(text, new IdentifiantPhoto(photo.id()));
        } catch (DataAccessException e) {
            throw new PhotoTechnicalException("Erreur technique lors de l'ajout du commentaire.", e);
        }
    }

    public void supprimerCommentaire(IdentifiantCommentaire identifiant) {
        photoDao.supprimerCommentaire(identifiant);
    }

    // ------------------------------------------------------------ Utilitaires

    /** Convertit "public", "PUBLIC"… en Visibility. */
    private static Visibility parseVisibility(String value) {
        try {
            return Visibility.valueOf(value.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new PhotoBusinessException("Visibilité invalide : " + value
                    + " (valeurs acceptées : " + Arrays.toString(Visibility.values()) + ").");
        }
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    private static String contentType(String filename) {
        String extension = filename.substring(filename.lastIndexOf('.') + 1)
                .toLowerCase(Locale.ROOT);
        return extension.equals("png") ? "image/png" : "image/jpeg";
    }
}
