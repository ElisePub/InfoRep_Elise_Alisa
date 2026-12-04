package local.epul4a.fotosharing.repository;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

import local.epul4a.fotosharing.domain.Visibility;
import local.epul4a.fotosharing.model.IdentifiantCommentaire;
import local.epul4a.fotosharing.model.IdentifiantPhoto;
import local.epul4a.fotosharing.model.Photo;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

@Repository
public class PhotoDaoImpl implements PhotoDao {
    private static final String SELECT_PHOTO = """
            SELECT id, title, description, original_filename, storage_filename,
                   thumbnail_filename, content_type, size_bytes, visibility,
                   owner_id, created_at
            FROM photo
            """;

    private static final RowMapper<Photo> PHOTO_MAPPER = (rs, rowNum) -> {
        Timestamp created = rs.getTimestamp("created_at");
        return new Photo(
                rs.getLong("id"), rs.getString("title"), rs.getString("description"),
                rs.getString("original_filename"), rs.getString("storage_filename"),
                rs.getString("thumbnail_filename"), rs.getString("content_type"),
                rs.getLong("size_bytes"), Visibility.valueOf(rs.getString("visibility")),
                rs.getLong("owner_id"), created == null ? null : created.toInstant());
    };

    private final JdbcTemplate jdbc;

    public PhotoDaoImpl(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Photo recupererPhotoParNomFichier(String storageFilename) {
        List<Photo> photos = jdbc.query(SELECT_PHOTO + "WHERE storage_filename = ?",
                PHOTO_MAPPER, storageFilename);
        return photos.isEmpty() ? null : photos.get(0);
    }

    @Override
    public void ajouterPhoto(String title, String originalFilename, String storageFilename,
                             String contentType, long sizeBytes) {
        ensureDemoUser();
        jdbc.update("""
                INSERT IGNORE INTO photo
                (title, original_filename, storage_filename, content_type,
                 size_bytes, visibility, owner_id)
                VALUES (?, ?, ?, ?, ?, 'PUBLIC',
                        (SELECT id FROM utilisateur WHERE username = 'demo'))
                """,
                title, originalFilename, storageFilename, contentType, sizeBytes);
    }

    /** Les noms de colonnes sont fixes : seules les valeurs passent en paramètres (?). */
    @Override
    public boolean modifierPhoto(String storageFilename, String title,
                                 String description, Visibility visibility) {
        List<String> assignments = new ArrayList<>();
        List<Object> values = new ArrayList<>();
        if (title != null) {
            assignments.add("title = ?");
            values.add(title);
        }
        if (description != null) {
            assignments.add("description = ?");
            values.add(description);
        }
        if (visibility != null) {
            assignments.add("visibility = ?");
            values.add(visibility.name());
        }
        if (assignments.isEmpty()) {
            return false;
        }
        values.add(storageFilename);
        String sql = "UPDATE photo SET " + String.join(", ", assignments)
                + " WHERE storage_filename = ?";
        return jdbc.update(sql, values.toArray()) > 0;
    }

    @Override
    public boolean supprimerPhoto(IdentifiantPhoto identifiant) {
        return jdbc.update("DELETE FROM photo WHERE id = ?", identifiant.value()) > 0;
    }

    @Override
    public void ajouterCommentaire(String commentaire, IdentifiantPhoto identifiant) {
        ensureDemoUser();
        jdbc.update("""
                INSERT INTO commentaire (text, photo_id, author_id)
                VALUES (?, ?, (SELECT id FROM utilisateur WHERE username = 'demo'))
                """, commentaire, identifiant.value());
    }

    @Override
    public void supprimerCommentaire(IdentifiantCommentaire identifiant) {
        jdbc.update("DELETE FROM commentaire WHERE id = ?", identifiant.value());
    }

    /** Crée l'utilisateur demo, propriétaire et auteur par défaut tant qu'il n'y a pas de connexion. */
    private void ensureDemoUser() {
        jdbc.update("""
                INSERT IGNORE INTO utilisateur
                (username, email, password_hash, role, enabled)
                VALUES ('demo', 'demo@fotosharing.local', 'not-used', 'USER', TRUE)
                """);
    }
}
