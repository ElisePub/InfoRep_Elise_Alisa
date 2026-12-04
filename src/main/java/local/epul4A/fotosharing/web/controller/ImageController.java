package local.epul4a.fotosharing.controller;

import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import local.epul4a.fotosharing.domain.Visibility;
import local.epul4a.fotosharing.dto.PhotoDto;
import local.epul4a.fotosharing.mapper.PhotoMapper;
import local.epul4a.fotosharing.model.IdentifiantPhoto;
import local.epul4a.fotosharing.model.ImageInfo;
import local.epul4a.fotosharing.model.PageResult;
import local.epul4a.fotosharing.model.Photo;
import local.epul4a.fotosharing.service.FilesStorageService;
import local.epul4a.fotosharing.service.PhotoService;
import local.epul4a.fotosharing.service.StorageException;
import org.springframework.core.io.Resource;
import org.springframework.dao.DataAccessException;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/images")
public class ImageController {
    /** Nombre d'images par page si le client n'en demande pas. */
    private static final int DEFAULT_PAGE_SIZE = 12;
    /** Borne haute de size, pour qu'un client ne demande pas toute la galerie d'un coup. */
    private static final int MAX_PAGE_SIZE = 50;
    /** Longueur maximale du titre (colonne photo.title VARCHAR(100)). */
    private static final int MAX_TITLE_LENGTH = 100;
    /**
     * Longueur maximale de la description. La colonne TEXT accepte 65 535 octets,
     * soit environ 16 000 caractères en utf8mb4 (4 octets max par caractère) :
     * 2 000 reste largement en dessous et suffit pour une description.
     */
    private static final int MAX_DESCRIPTION_LENGTH = 2000;

    private final FilesStorageService storage;
    private final PhotoService photoService;
    private final PhotoMapper photoMapper;

    public ImageController(FilesStorageService storage, PhotoService photoService,
                            PhotoMapper photoMapper) {
        this.storage = storage;
        this.photoService = photoService;
        this.photoMapper = photoMapper;
    }

    @GetMapping("/photo/recuperer")
    @ResponseBody
    public PhotoDto recupererPhotoAvecMiniatureEtDescription(@RequestParam("id") Long id) {
        IdentifiantPhoto identifiantPhoto = new IdentifiantPhoto(id);
        Photo photo = photoService.recupererPhoto(identifiantPhoto);
        return photoMapper.domainToDto(photo);
    }

    @PostMapping("/photo/supprimer")
    @ResponseBody
    public void supprimerPhoto(@RequestParam("id") Long id) {
        IdentifiantPhoto identifiantPhoto = new IdentifiantPhoto(id);
        try {
            Photo photo = photoService.recupererPhoto(identifiantPhoto);
            photoService.supprimerPhoto(identifiantPhoto);
            if (photo != null) {
                storage.delete(photo.storageFilename());
                if (photo.thumbnailFilename() != null) {
                    storage.delete(photo.thumbnailFilename());
                }
            }
        } catch (DataAccessException ignored) {
            photoService.supprimerPhoto(identifiantPhoto);
        }
    }

    /**
     * Galerie paginée : GET /images?page=0&size=12 (page commence à 0).
     * Le mapping est vide (et non "/") pour répondre à /images, l'adresse des redirections.
     */
    @GetMapping
    public String listImages(@RequestParam(defaultValue = "0") int page,
                             @RequestParam(defaultValue = "" + DEFAULT_PAGE_SIZE) int size,
                             Model model) {
        List<ImageInfo> images = storage.list();
        try {
            photoService.synchronizeExistingImages(images);
        } catch (DataAccessException ignored) {
            // La galerie reste disponible même si MariaDB est momentanément indisponible.
        }
        int safeSize = Math.min(Math.max(1, size), MAX_PAGE_SIZE);
        PageResult<ImageInfo> result = PageResult.of(images, page, safeSize);
        model.addAttribute("images", result.content());
        model.addAttribute("page", result);
        return "images";
    }

    /** Affiche le formulaire d'envoi. */
    @GetMapping("/new")
    public String newImage() {
        return "upload_form";
    }

    /** Reçoit l'image envoyée par le formulaire (Post/Redirect/Get). */
    @PostMapping("/upload")
    public String uploadImage(@RequestParam("file") MultipartFile file,
                              RedirectAttributes redirectAttributes) {
        try {
            String name = storage.save(file);
            try {
                photoService.registerUploadedPhoto(file, name);
            } catch (DataAccessException e) {
                storage.delete(name);
                throw e;
            }
            redirectAttributes.addFlashAttribute("message", "Image enregistrée : " + name);
            return "redirect:/images";
        } catch (StorageException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
            return "redirect:/images/new";
        } catch (DataAccessException e) {
            redirectAttributes.addFlashAttribute("error", "Le fichier a été envoyé, mais l'enregistrement en base a échoué.");
            return "redirect:/images/new";
        }
    }

    /**
     * Modifie le titre, la description et/ou la visibilité d'une image.
     * Chaque champ est facultatif : un champ absent ou vide n'est pas modifié.
     * Les valeurs invalides (titre ou description trop longs, visibilité inconnue)
     * renvoient vers la galerie avec un message d'erreur, sans rien modifier.
     */
    @PostMapping("/{filename:.+}/update")
    public String updateImage(@PathVariable String filename,
                              @RequestParam(required = false) String title,
                              @RequestParam(required = false) String description,
                              @RequestParam(required = false) String visibility,
                              RedirectAttributes redirectAttributes) {
        String newTitle = blankToNull(title);
        String newDescription = blankToNull(description);
        String visibilityValue = blankToNull(visibility);

        if (newTitle == null && newDescription == null && visibilityValue == null) {
            redirectAttributes.addFlashAttribute("error", "Aucune modification demandée.");
            return "redirect:/images";
        }
        if (newTitle != null && newTitle.length() > MAX_TITLE_LENGTH) {
            redirectAttributes.addFlashAttribute("error",
                    "Le titre ne doit pas dépasser " + MAX_TITLE_LENGTH + " caractères.");
            return "redirect:/images";
        }
        if (newDescription != null && newDescription.length() > MAX_DESCRIPTION_LENGTH) {
            redirectAttributes.addFlashAttribute("error",
                    "La description ne doit pas dépasser " + MAX_DESCRIPTION_LENGTH + " caractères.");
            return "redirect:/images";
        }
        Visibility newVisibility = null;
        if (visibilityValue != null) {
            newVisibility = parseVisibility(visibilityValue);
            if (newVisibility == null) {
                redirectAttributes.addFlashAttribute("error", "Visibilité invalide : " + visibilityValue
                        + " (valeurs acceptées : " + Arrays.toString(Visibility.values()) + ").");
                return "redirect:/images";
            }
        }

        try {
            if (photoService.updatePhotoMetadata(filename, newTitle, newDescription, newVisibility)) {
                redirectAttributes.addFlashAttribute("message", "Image modifiée : " + filename);
            } else {
                redirectAttributes.addFlashAttribute("error", "Image introuvable : " + filename);
            }
        } catch (DataAccessException e) {
            redirectAttributes.addFlashAttribute("error", "La modification n'a pas pu être enregistrée en base.");
        }
        return "redirect:/images";
    }

    /** Renvoie l'image elle-même, avec le bon Content-Type, pour qu'elle s'affiche dans <img>. */
    @GetMapping("/{filename:.+}")
    public ResponseEntity<Resource> getImage(@PathVariable String filename) {
        Resource file = storage.load(filename);
        return ResponseEntity.ok()
                .contentType(storage.contentType(filename))
                .cacheControl(CacheControl.maxAge(Duration.ofMinutes(10)))
                .header("X-Content-Type-Options", "nosniff")
                .body(file);
    }

    /** Suppression depuis la galerie : requête POST (jamais GET, qui doit rester sans effet de bord). */
    @PostMapping("/delete")
    public String deleteImage(@RequestParam("filename") String filename,
                              RedirectAttributes redirectAttributes) {
        boolean deletedFromDisk = storage.delete(filename);
        boolean deletedFromDatabase = false;
        try {
            deletedFromDatabase = photoService.deletePhotoMetadata(filename);
        } catch (DataAccessException ignored) {
            // On garde le résultat de la suppression sur disque si MariaDB est indisponible.
        }
        if (deletedFromDisk || deletedFromDatabase) {
            redirectAttributes.addFlashAttribute("message", "Image supprimée : " + filename);
        } else {
            redirectAttributes.addFlashAttribute("error", "Image introuvable : " + filename);
        }
        return "redirect:/images";
    }

    /** Convertit "public", "PUBLIC"… en Visibility ; renvoie null si la valeur n'existe pas dans l'enum. */
    private static Visibility parseVisibility(String value) {
        try {
            return Visibility.valueOf(value.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }
}
