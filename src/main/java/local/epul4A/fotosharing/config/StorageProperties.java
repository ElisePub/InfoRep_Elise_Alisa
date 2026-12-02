package local.epul4a.uploaddemo.config;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
/**
 * Propriétés dont la clé commence par « storage. » dans application.properti
 es.
 * Exemple : storage.location=uploads
 */
@ConfigurationProperties(prefix = "storage")
public record StorageProperties(@DefaultValue("uploads") String location) { }