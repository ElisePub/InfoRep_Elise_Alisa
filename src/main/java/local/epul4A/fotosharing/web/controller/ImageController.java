package local.epul4a.fotosharing.controller;

import java.time.Duration;

import local.epul4a.fotosharing.model.ImageInfo;
import local.epul4a.fotosharing.service.FilesStorageService;
import local.epul4a.fotosharing.service.PhotoService;
import local.epul4a.fotosharing.service.StorageException;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.dao.DataAccessException;

@Controller
public class ImageController {
    private final FilesStorageService storage;
    private final PhotoService photos;

    public ImageController(FilesStorageService storage, PhotoService photos) {
        this.storage = storage;
        this.photos = photos;
    }

    /** Galerie : récupère la liste des images et l'envoie à images.html. */
    @GetMapping("/images")
    public String listImages(Model model) {
        java.util.List<ImageInfo> images = storage.list();
        try {
            photos.synchronizeExistingImages(images);
        } catch (DataAccessException ignored) {
            // The gallery remains available even if MariaDB is temporarily unavailable.
        }
        model.addAttribute("images", images);
        return "images";
    }

    /** Affiche le formulaire d'envoi. */
    @GetMapping("/images/new")
    public String newImage() {
        return "upload_form";
    }

    /** Reçoit l'image envoyée par le formulaire (Post/Redirect/Get). */
    @PostMapping("/images/upload")
    public String uploadImage(@RequestParam("file") MultipartFile file,
                              RedirectAttributes redirectAttributes) {
        try {
            String name = storage.save(file);
            try {
                photos.registerUploadedPhoto(file, name);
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

    /** Renvoie l'image elle-même, avec le bon Content-Type, pour qu'elle s'a
     ffiche dans <img>. */
    @GetMapping("/images/{filename:.+}")
    public ResponseEntity<Resource> getImage(@PathVariable String filename) {
        Resource file = storage.load(filename);
        return ResponseEntity.ok()
                .contentType(storage.contentType(filename))
                .cacheControl(CacheControl.maxAge(Duration.ofMinutes(10)))
                .header("X-Content-Type-Options", "nosniff")
                .body(file);
    }

    /** Suppression : requête POST (jamais GET, qui doit rester sans effet de
     bord). */
    @PostMapping("/images/delete")
    public String deleteImage(@RequestParam("filename") String filename,
                              RedirectAttributes redirectAttributes) {
        boolean deletedFromDisk = storage.delete(filename);
        boolean deletedFromDatabase = false;
        try {
            deletedFromDatabase = photos.deletePhotoMetadata(filename);
        } catch (DataAccessException ignored) {
            // Keep the disk deletion result if MariaDB is unavailable.
        }
        if (deletedFromDisk || deletedFromDatabase) {
            redirectAttributes.addFlashAttribute("message", "Image supprimée : " + filename);
        } else {
            redirectAttributes.addFlashAttribute("error", "Image introuvable : " + filename);
        }
        return "redirect:/images";
    }
}
