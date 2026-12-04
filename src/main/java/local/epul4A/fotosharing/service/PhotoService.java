package local.epul4a.fotosharing.service;

import java.util.List;
import java.util.Locale;

import local.epul4a.fotosharing.model.IdentifiantCommentaire;
import local.epul4a.fotosharing.model.IdentifiantPhoto;
import local.epul4a.fotosharing.model.ImageInfo;
import local.epul4a.fotosharing.model.Photo;
import local.epul4a.fotosharing.repository.PhotoDao;
import local.epul4a.fotosharing.repository.PhotoDaoImpl;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class PhotoService {
    private final JdbcTemplate jdbc;
    public final PhotoDao photoDao;

    public PhotoService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
        this.photoDao = new PhotoDaoImpl(jdbc);
    }

    public Photo recupererPhoto(IdentifiantPhoto identifiant) {
        return photoDao.recupererPhoto(identifiant);
    }

    public void ajouterCommentaire(String commentaire, IdentifiantPhoto identifiant) {
        photoDao.ajouterCommentaire(commentaire, identifiant);
    }

    public void supprimerCommentaire(IdentifiantCommentaire identifiant) {
        photoDao.supprimerCommentaire(identifiant);
    }

    public boolean supprimerPhoto(IdentifiantPhoto identifiant) {
        return photoDao.supprimerPhoto(identifiant);
    }

    public void synchronizeExistingImages(List<ImageInfo> images) {
        ensureDemoOwner();
        for (ImageInfo image : images) {
            String filename = image.name();
            Integer count = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM photo WHERE storage_filename = ?",
                    Integer.class,
                    filename);

            if (count == null || count == 0) {
                jdbc.update("""
                        INSERT INTO photo
                        (title, original_filename, storage_filename, content_type,
                         size_bytes, visibility, owner_id)
                        VALUES (?, ?, ?, ?, ?, 'PUBLIC',
                                (SELECT id FROM utilisateur WHERE username = 'demo'))
                        """,
                        filename,
                        filename,
                        filename,
                        contentType(filename),
                        image.sizeBytes());
            }
        }
    }

    public void registerUploadedPhoto(MultipartFile file, String storageFilename) {
        ensureDemoOwner();
        jdbc.update("""
                INSERT IGNORE INTO photo
                (title, original_filename, storage_filename, content_type,
                 size_bytes, visibility, owner_id)
                VALUES (?, ?, ?, ?, ?, 'PUBLIC',
                        (SELECT id FROM utilisateur WHERE username = 'demo'))
                """,
                storageFilename,
                file.getOriginalFilename(),
                storageFilename,
                contentType(storageFilename),
                file.getSize());
    }

    public boolean deletePhotoMetadata(String storageFilename) {
        ensureDemoOwner();
        return jdbc.update("DELETE FROM photo WHERE storage_filename = ?", storageFilename) > 0;
    }

    private void ensureDemoOwner() {
        jdbc.update("""
                INSERT IGNORE INTO utilisateur
                (username, email, password_hash, role, enabled)
                VALUES ('demo', 'demo@fotosharing.local', 'not-used', 'USER', TRUE)
                """);
    }

    private static String contentType(String filename) {
        String extension = filename.substring(filename.lastIndexOf('.') + 1)
                .toLowerCase(Locale.ROOT);
        return extension.equals("png") ? "image/png" : "image/jpeg";
    }
}
