package local.epul4a.fotosharing.repository;

import java.sql.Timestamp;

import local.epul4a.fotosharing.domain.Visibility;
import local.epul4a.fotosharing.model.IdentifiantCommentaire;
import local.epul4a.fotosharing.model.IdentifiantPhoto;
import local.epul4a.fotosharing.model.Photo;
import org.springframework.jdbc.core.JdbcTemplate;

public class PhotoDaoImpl implements PhotoDao {
    private final JdbcTemplate jdbc;

    public PhotoDaoImpl(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Photo recupererPhoto(IdentifiantPhoto identifiant) {
        return jdbc.queryForObject("""
                SELECT id, title, description, original_filename, storage_filename,
                       thumbnail_filename, content_type, size_bytes, visibility,
                       owner_id, created_at
                FROM photo WHERE id = ?
                """, (rs, rowNum) -> {
            Timestamp created = rs.getTimestamp("created_at");
            return new Photo(
                    rs.getLong("id"), rs.getString("title"), rs.getString("description"),
                    rs.getString("original_filename"), rs.getString("storage_filename"),
                    rs.getString("thumbnail_filename"), rs.getString("content_type"),
                    rs.getLong("size_bytes"), Visibility.valueOf(rs.getString("visibility")),
                    rs.getLong("owner_id"), created == null ? null : created.toInstant());
        }, identifiant.value());
    }

    @Override
    public void ajouterCommentaire(String commentaire, IdentifiantPhoto identifiant) {
        ensureDemoAuthor();
        jdbc.update("""
                INSERT INTO commentaire (text, photo_id, author_id)
                VALUES (?, ?, (SELECT id FROM utilisateur WHERE username = 'demo'))
                """, commentaire, identifiant.value());
    }

    @Override
    public void supprimerCommentaire(IdentifiantCommentaire identifiant) {
        jdbc.update("DELETE FROM commentaire WHERE id = ?", identifiant.value());
    }

    @Override
    public boolean supprimerPhoto(IdentifiantPhoto identifiant) {
        return jdbc.update("DELETE FROM photo WHERE id = ?", identifiant.value()) > 0;
    }

    private void ensureDemoAuthor() {
        jdbc.update("""
                INSERT IGNORE INTO utilisateur
                (username, email, password_hash, role, enabled)
                VALUES ('demo', 'demo@fotosharing.local', 'not-used', 'USER', TRUE)
                """);
    }
}
