package local.epul4a.fotosharing.model;

import java.time.Instant;
import local.epul4a.fotosharing.domain.PermissionLevel;

/** Une photo partagée avec l'utilisateur courant, telle qu'affichée dans la page « Partagées avec moi ». */
public record SharedPhoto(
        String storageFilename,
        String title,
        String ownerUsername,
        PermissionLevel permissionLevel,
        Instant sharedAt) {
}
