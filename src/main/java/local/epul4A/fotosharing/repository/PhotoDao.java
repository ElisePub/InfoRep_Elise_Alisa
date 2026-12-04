package local.epul4a.fotosharing.repository;

import local.epul4a.fotosharing.model.IdentifiantCommentaire;
import local.epul4a.fotosharing.model.IdentifiantPhoto;
import local.epul4a.fotosharing.model.Photo;

public interface PhotoDao {
    Photo recupererPhoto(IdentifiantPhoto identifiant);
    void ajouterCommentaire(String commentaire, IdentifiantPhoto identifiant);
    void supprimerCommentaire(IdentifiantCommentaire identifiant);
    boolean supprimerPhoto(IdentifiantPhoto identifiant);
}