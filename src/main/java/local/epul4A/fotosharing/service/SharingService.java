package local.epul4a.fotosharing.service;

import java.util.List;

import local.epul4a.fotosharing.domain.PermissionLevel;
import local.epul4a.fotosharing.model.PageResult;
import local.epul4a.fotosharing.model.SharedPhoto;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;

/** Partage de photos entre utilisateurs (table partage). */
@Service
public class SharingService {
    private static final RowMapper<SharedPhoto> SHARED_PHOTO_MAPPER = (rs, rowNum) -> new SharedPhoto(
            rs.getString("storage_filename"),
            rs.getString("title"),
            rs.getString("owner_username"),
            PermissionLevel.valueOf(rs.getString("permission_level")),
            rs.getTimestamp("created_at").toInstant());

    private final JdbcTemplate jdbc;

    public SharingService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Photos partagées avec username, les plus récentes d'abord ; la pagination est faite par la base. */
    public PageResult<SharedPhoto> sharedWith(String username, int page, int size) {
        Long total = jdbc.queryForObject("""
                SELECT COUNT(*)
                FROM partage p
                JOIN utilisateur u ON u.id = p.user_id
                WHERE u.username = ?
                """, Long.class, username);
        long totalItems = total == null ? 0 : total;

        int lastPage = (int) Math.max(0, (totalItems - 1) / size);
        int safePage = Math.min(Math.max(0, page), lastPage);

        List<SharedPhoto> content = jdbc.query("""
                SELECT ph.storage_filename, ph.title, o.username AS owner_username,
                       p.permission_level, p.created_at
                FROM partage p
                JOIN utilisateur u ON u.id = p.user_id
                JOIN photo ph      ON ph.id = p.photo_id
                JOIN utilisateur o ON o.id = ph.owner_id
                WHERE u.username = ?
                ORDER BY p.created_at DESC, p.id DESC
                LIMIT ? OFFSET ?
                """, SHARED_PHOTO_MAPPER, username, size, safePage * size);

        return new PageResult<>(content, safePage, size, totalItems);
    }

    /**
     * Partage une photo de ownerUsername avec targetUsername.
     * Si la photo est déjà partagée avec cet utilisateur, son niveau de droit est mis à jour.
     */
    public void share(String ownerUsername, String storageFilename,
                      String targetUsername, PermissionLevel level) {
        Long photoId = findOwnedPhotoId(ownerUsername, storageFilename);
        if (photoId == null) {
            throw new SharingException("Photo introuvable ou dont vous n'êtes pas propriétaire : " + storageFilename);
        }
        Long targetId = findEnabledUserId(targetUsername);
        if (targetId == null) {
            throw new SharingException("Utilisateur introuvable : " + targetUsername);
        }
        if (targetUsername.equals(ownerUsername)) {
            throw new SharingException("Vous ne pouvez pas partager une photo avec vous-même.");
        }
        jdbc.update("""
                INSERT INTO partage (photo_id, user_id, permission_level)
                VALUES (?, ?, ?)
                ON DUPLICATE KEY UPDATE permission_level = VALUES(permission_level)
                """, photoId, targetId, level.name());
    }

    /** Retire le partage d'une photo de ownerUsername avec targetUsername ; false si ce partage n'existait pas. */
    public boolean revoke(String ownerUsername, String storageFilename, String targetUsername) {
        return jdbc.update("""
                DELETE p
                FROM partage p
                JOIN photo ph      ON ph.id = p.photo_id
                JOIN utilisateur o ON o.id = ph.owner_id
                JOIN utilisateur u ON u.id = p.user_id
                WHERE ph.storage_filename = ? AND o.username = ? AND u.username = ?
                """, storageFilename, ownerUsername, targetUsername) > 0;
    }

    private Long findOwnedPhotoId(String ownerUsername, String storageFilename) {
        List<Long> ids = jdbc.queryForList("""
                SELECT ph.id
                FROM photo ph
                JOIN utilisateur o ON o.id = ph.owner_id
                WHERE ph.storage_filename = ? AND o.username = ?
                """, Long.class, storageFilename, ownerUsername);
        return ids.isEmpty() ? null : ids.get(0);
    }

    private Long findEnabledUserId(String username) {
        List<Long> ids = jdbc.queryForList(
                "SELECT id FROM utilisateur WHERE username = ? AND enabled = TRUE",
                Long.class, username);
        return ids.isEmpty() ? null : ids.get(0);
    }
}
