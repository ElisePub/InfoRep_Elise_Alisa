package local.epul4a.fotosharing.dto;

import java.time.Instant;
import local.epul4a.fotosharing.domain.Role;

/** Utilisateur exposé à l'extérieur : n'inclut jamais password_hash. */
public record UtilisateurDto(
        Long id,
        String username,
        String email,
        Role role,
        boolean enabled,
        Instant createdAt) {
}
