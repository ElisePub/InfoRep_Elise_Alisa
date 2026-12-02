package local.epul4a.uploaddemo.service;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;
import local.epul4a.uploaddemo.config.StorageProperties;
import local.epul4a.uploaddemo.model.ImageInfo;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
@Service
public class FilesStorageService {
    /** Extensions autorisées et type de contenu correspondant. */
    private static final Map<String, MediaType> ALLOWED = Map.of(
            "png", MediaType.IMAGE_PNG,
            "jpg", MediaType.IMAGE_JPEG,
            "jpeg", MediaType.IMAGE_JPEG);
    private static final int MAX_NAME_LENGTH = 100;
    private final Path root;
    public FilesStorageService(StorageProperties properties) {
        this.root = Path.of(properties.location()).toAbsolutePath().normalize
                ();
        try {
            Files.createDirectories(root); // crée le dossier s'il n
            'existe pas
        } catch (IOException e) {
            throw new StorageException("Impossible de créer le dossier de sto
                    ckage : " + root, e);
        }
    }
    /** Enregistre l'image et renvoie le nom sous lequel elle est stockée. */
    public String save(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new StorageException("Aucun fichier sélectionné.");
        }
        String name = sanitize(file.getOriginalFilename());
        String extension = extensionOf(name);
        if (!ALLOWED.containsKey(extension)) {
            throw new StorageException(
                    "Type non autorisé : seuls les fichiers PNG et JPEG (.png
                    , .jpg, .jpeg) sont acceptés.");
        }
// On ne fait pas confiance à l'extension ni au Content-Type envoyé p
        ar le navigateur :
// on vérifie les premiers octets du fichier (la « signature »).
        try (InputStream in = file.getInputStream()) {
            if (!matchesSignature(extension, in.readNBytes(8))) {
                throw new StorageException("Le contenu du fichier ne correspo
                        nd pas à une image PNG ou JPEG.");
            }
        } catch (IOException e) {
            throw new StorageException("Impossible de lire le fichier envoyé.
                    ", e);
        }
        Path target = resolveInside(name);
        try (InputStream in = file.getInputStream()) {
            Files.copy(in, target); // sans REPLACE_EXISTING
: refuse d'écraser
        } catch (FileAlreadyExistsException e) {
            throw new StorageException("Une image nommée « " + name + " » exi
                    ste déjà.");
        } catch (IOException e) {
            throw new StorageException("Échec de l'enregistrement du fichier.
                    ", e);
        }
        return name;
    }
    /** Charge une image enregistrée pour l'envoyer au navigateur. */
    public Resource load(String filename) {
        Path file = resolveInside(filename);
        if (!ALLOWED.containsKey(extensionOf(filename)) || !Files.isRegularFi
        le(file)) {
            throw new ImageNotFoundException(filename);
        }
        return new FileSystemResource(file);
    }
    /** Type de contenu (image/png ou image/jpeg) à renvoyer pour ce fichier.
     */
    public MediaType contentType(String filename) {
        MediaType type = ALLOWED.get(extensionOf(filename));
        if (type == null) {
            throw new ImageNotFoundException(filename);
        }
        return type;
    }
    /** Liste triée des images présentes dans le dossier. */
    public List<ImageInfo> list() {
        try (Stream<Path> files = Files.list(root)) { // le flux est
            fermé par try-with-resources
            return files
                    .filter(Files::isRegularFile)
                    .filter(p -> ALLOWED.containsKey(extensionOf(p.getFileNam
                            e().toString())))
                    .sorted()
                    .map(p -> new ImageInfo(p.getFileName().toString(), sizeO
                            f(p)))
                    .toList();
        } catch (IOException e) {
            throw new StorageException("Impossible de lire le dossier de stoc
                    kage.", e);
        }
    }
    /** Supprime une image ; renvoie false si elle n'existait pas. */
    public boolean delete(String filename) {
        Path file = resolveInside(filename);
        try {
            return Files.deleteIfExists(file);
        } catch (IOException e) {
            throw new StorageException("Échec de la suppression de l'image.",
                    e);
        }
    }
    // ------------------------------------------------------------------ mét
    hodes privées
    /** Ne garde que le nom du fichier (sans dossier) et remplace les caractè
     res douteux. */
    private static String sanitize(String originalName) {
        if (originalName == null) {
            throw new StorageException("Nom de fichier manquant.");
        }
        String name = originalName.replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1); // sup
        prime tout chemin
                name = name.replaceAll("[^A-Za-z0-9._-]", "_"); // car
        actères sûrs uniquement
        if (name.isBlank() || name.startsWith(".") || name.length() > MAX_NAM
        E_LENGTH) {
            throw new StorageException("Nom de fichier invalide (100 caractèr
                    es maximum, sans point initial).");
        }
        return name;
    }
    private static String extensionOf(String filename) {
        int dot = filename.lastIndexOf('.');
        return dot < 0 ? "" : filename.substring(dot + 1).toLowerCase(Locale.
                ROOT);
    }
    /** PNG : 89 50 4E 47 0D 0A 1A 0A ; JPEG : FF D8 FF. */
    private static boolean matchesSignature(String extension, byte[] h) {
        if (extension.equals("png")) {
            return h.length >= 8
                    && (h[0] & 0xFF) == 0x89 && h[1] == 'P' && h[2] == 'N' &&
                    h[3] == 'G'
                    && h[4] == 0x0D && h[5] == 0x0A && h[6] == 0x1A && h[7] =
                    = 0x0A;
        }
        return h.length >= 3 && (h[0] & 0xFF) == 0xFF && (h[1] & 0xFF) == 0xD
        8 && (h[2] & 0xFF) == 0xFF;
    }
    /** Construit le chemin dans le dossier de stockage et refuse toute sorti
     e de ce dossier. */
    private Path resolveInside(String filename) {
        try {
            Path path = root.resolve(filename).normalize();
            if (!path.startsWith(root) || path.equals(root)) {
                throw new ImageNotFoundException(filename);
            }
            return path;
        } catch (InvalidPathException e) {
            throw new ImageNotFoundException(filename);
        }
    }
    private static long sizeOf(Path path) {
        try {
            return Files.size(path);
        } catch (IOException e) {
            return 0;
        }
    }
}