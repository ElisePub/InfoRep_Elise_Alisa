package local.epul4a.fotosharing.controller;

import java.time.Duration;

import local.epul4a.fotosharing.dto.PhotoDto;
import local.epul4a.fotosharing.exception.PhotoBusinessException;
import local.epul4a.fotosharing.exception.PhotoTechnicalException;
import local.epul4a.fotosharing.mapper.PhotoMapper;
import local.epul4a.fotosharing.model.ImageInfo;
import local.epul4a.fotosharing.model.PageResult;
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

/**
 * Galerie et images. Le contrôleur ne fait que de l'HTTP (paramètres, messages, redirections) :
 * toute la logique est dans PhotoService.
 */
@Controller
@RequestMapping("/images")
public class ImageController {
    /** Nombre d'images par page si le client n'en demande pas. */
    private static final int DEFAULT_PAGE_SIZE = 12;

    private final PhotoService photoService;
    private final PhotoMapper photoMapper;

    public ImageController(PhotoService photoService, PhotoMapper photoMapper) {
        this.photoService = photoService;
        this.photoMapper = photoMapper;
    }

    /**
     * Galerie paginée : GET /images?page=0&size=12 (page commence à 0).
     * Le mapping est vide (et non "/") pour répondre à /images, l'adresse des redirections.
     */
    @GetMapping
    public String listImages(@RequestParam(defaultValue = "0") int page,
                             @RequestParam(defaultValue = "" + DEFAULT_PAGE_SIZE) int size,
                             Model model) {
        PageResult<ImageInfo> result = photoService.listerImages(page, size);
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
                              RedirectAttributes redirectAttributes)
            throws PhotoTechnicalException {
        try {
            String name = photoService.enregistrerPhoto(file);
            redirectAttributes.addFlashAttribute("message", "Image enregistrée : " + name);
            return "redirect:/images";
        } catch (StorageException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        } catch (DataAccessException e) {
            redirectAttributes.addFlashAttribute("error", "L'enregistrement en base a échoué : l'image n'a pas été ajoutée.");
        }
        return "redirect:/images/new";
    }

    /*
     * Deux endpoints GET pour une même photo, qui ne renvoient pas la même chose :
     *
     *   GET /images/{filename}          → le FICHIER image (octets JPEG/PNG), lu sur le disque.
     *                                     Utilisé par <img src="..."> dans les templates.
     *
     *   GET /images/{filename}/metadata → les MÉTADONNÉES (titre, description, visibilité,
     *                                     propriétaire, date…), lues en base et renvoyées en JSON.
     *                                     Utilisé par un client d'API ou une future page de détail.
     *
     * Une page de détail appellerait les deux : les métadonnées pour le texte, le fichier pour l'image.
     */

    /** Renvoie le fichier image lui-même, avec le bon Content-Type, pour qu'il s'affiche dans <img>. */
    @GetMapping("/{filename:.+}")
    public ResponseEntity<Resource> getImage(@PathVariable String filename) {
        return ResponseEntity.ok()
                .contentType(photoService.typeDeContenu(filename))
                .cacheControl(CacheControl.maxAge(Duration.ofMinutes(10)))
                .header("X-Content-Type-Options", "nosniff")
                .body(photoService.chargerFichier(filename));
    }

    /**
     * Renvoie les métadonnées de la photo en JSON (PhotoDto) ; 404 si elle n'est pas en base.
     * Le mapper transforme l'objet métier Photo en PhotoDto, qui n'expose pas les noms
     * de fichiers internes (storage_filename, thumbnail_filename).
     */
    @GetMapping("/{filename:.+}/metadata")
    @ResponseBody
    public ResponseEntity<PhotoDto> getImageMetadata(@PathVariable String filename)
            throws PhotoBusinessException, PhotoTechnicalException {
        try {
            return ResponseEntity.ok(photoMapper.domainToDto(photoService.recupererPhoto(filename)));
        } catch (PhotoBusinessException e) {
            return ResponseEntity.notFound().build();
        } catch (PhotoTechnicalException e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * Modifie le titre, la description et/ou la visibilité : POST /images/{filename}/update.
     * Chaque champ est facultatif : un champ absent ou vide n'est pas modifié.
     */
    @PostMapping("/{filename:.+}/update")
    public String updateImage(@PathVariable String filename,
                              @RequestParam(required = false) String title,
                              @RequestParam(required = false) String description,
                              @RequestParam(required = false) String visibility,
                              RedirectAttributes redirectAttributes)
            throws PhotoBusinessException, PhotoTechnicalException {
        try {
            photoService.modifierPhoto(filename, title, description, visibility);
            redirectAttributes.addFlashAttribute("message", "Image modifiée : " + filename);
        } catch (PhotoBusinessException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        } catch (DataAccessException e) {
            redirectAttributes.addFlashAttribute("error", "La modification n'a pas pu être enregistrée en base.");
        } catch (PhotoTechnicalException e) {
            redirectAttributes.addFlashAttribute("error", "Erreur technique : la modification n'a pas pu être effectuée.");
        }
        return "redirect:/images";
    }

    /** Suppression : POST /images/{filename}/delete (jamais GET, qui doit rester sans effet de bord). */
    @PostMapping("/{filename:.+}/delete")
    public String deleteImage(@PathVariable String filename,
                              RedirectAttributes redirectAttributes)
            throws PhotoBusinessException, PhotoTechnicalException {
        try {
            photoService.supprimerPhoto(filename);
            redirectAttributes.addFlashAttribute("message", "Image supprimée : " + filename);
        } catch (PhotoBusinessException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        } catch (DataAccessException e) {
            redirectAttributes.addFlashAttribute("error", "La suppression a échoué en base : l'image n'a pas été supprimée.");
        } catch (PhotoTechnicalException e) {
            redirectAttributes.addFlashAttribute("error", "Erreur technique : la suppression n'a pas pu être effectuée.");

        }
        return "redirect:/images";
    }
}
