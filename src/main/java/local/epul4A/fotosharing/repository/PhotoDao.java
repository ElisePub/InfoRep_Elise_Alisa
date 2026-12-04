package local.epul4a.fotosharing.repository;

import local.epul4a.fotosharing.domain.Visibility;
import local.epul4a.fotosharing.model.IdentifiantCommentaire;
import local.epul4a.fotosharing.model.IdentifiantPhoto;
import local.epul4a.fotosharing.model.Photo;

/** Accès à la base pour les photos et leurs commentaires : uniquement du SQL, aucune règle métier. */
public interface PhotoDao {
    /** Photo stockée sous ce nom de fichier, ou null si elle n'est pas en base. */
    Photo recupererPhotoParNomFichier(String storageFilename);

    /** Ajoute la photo, appartenant à l'utilisateur demo ; ne fait rien si ce nom de fichier existe déjà. */
    void ajouterPhoto(String title, String originalFilename, String storageFilename,
                      String contentType, long sizeBytes);

    /** Met à jour uniquement les champs non null ; false si la photo n'existe pas. */
    boolean modifierPhoto(String storageFilename, String title, String description, Visibility visibility);

    boolean supprimerPhoto(IdentifiantPhoto identifiant);

    void ajouterCommentaire(String commentaire, IdentifiantPhoto identifiant);

    void supprimerCommentaire(IdentifiantCommentaire identifiant);
}
