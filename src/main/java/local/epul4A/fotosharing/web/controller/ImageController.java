package local.epul4a.fotosharing.controller;

import java.time.Duration;

import local.epul4a.fotosharing.dto.PhotoDto;
import local.epul4a.fotosharing.mapper.PhotoMapper;
import local.epul4a.fotosharing.model.IdentifiantPhoto;
import local.epul4a.fotosharing.model.ImageInfo;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class ImageController {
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

    @PostMapping("/photo/ajouterCommentaire")
    @ResponseBody
    public void ajouterCommentaire(@RequestParam("commentaire") String commentaire,
                                   @RequestParam("id") Long id) {
        photoService.ajouterCommentaire(commentaire, new IdentifiantPhoto(id));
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

    /** Galerie : récupère la liste des images et l'envoie à images.html. */
    @GetMapping("/images")
    public String listImages(Model model) {
        java.util.List<ImageInfo> images = storage.list();
        try {
            photoService.synchronizeExistingImages(images);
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

    /** Renvoie l'image elle-même, avec le bon Content-Type. */
    @GetMapping("/images/{filename:.+}")
    public ResponseEntity<Resource> getImage(@PathVariable String filename) {
        Resource file = storage.load(filename);
        return ResponseEntity.ok()
                .contentType(storage.contentType(filename))
                .cacheControl(CacheControl.maxAge(Duration.ofMinutes(10)))
                .header("X-Content-Type-Options", "nosniff")
                .body(file);
    }

    /** Suppression depuis la galerie : requête POST. */
    @PostMapping("/images/delete")
    public String deleteImage(@RequestParam("filename") String filename,
                              RedirectAttributes redirectAttributes) {
        boolean deletedFromDisk = storage.delete(filename);
        boolean deletedFromDatabase = false;
        try {
            deletedFromDatabase = photoService.deletePhotoMetadata(filename);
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
