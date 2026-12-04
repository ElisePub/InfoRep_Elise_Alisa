package local.epul4a.fotosharing.controller;

import local.epul4a.fotosharing.model.IdentifiantPhoto;
import local.epul4a.fotosharing.service.PhotoService;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Commentaires d'une photo : /images/{filename}/comments. */
@Controller
@RequestMapping("/images/{filename:.+}/comments")
public class CommentController {
    /** Longueur maximale d'un commentaire (la colonne TEXT en accepterait bien plus). */
    private static final int MAX_COMMENT_LENGTH = 2000;

    private final PhotoService photoService;

    public CommentController(PhotoService photoService) {
        this.photoService = photoService;
    }

    /**
     * TODO : liste paginée des commentaires de la photo.
     * Il manque pour cela une méthode de lecture des commentaires dans PhotoDao.
     */
    @GetMapping
    public String listComments(@PathVariable String filename) {
        return "redirect:/images";
    }

    /** Ajoute un commentaire sur la photo : POST /images/{filename}/comments (champ « commentaire »). */
    @PostMapping
    public String addComment(@PathVariable String filename,
                             @RequestParam("commentaire") String commentaire,
                             RedirectAttributes redirectAttributes) {
        String text = commentaire.strip();
        if (text.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Le commentaire est vide.");
            return "redirect:/images";
        }
        if (text.length() > MAX_COMMENT_LENGTH) {
            redirectAttributes.addFlashAttribute("error",
                    "Le commentaire ne doit pas dépasser " + MAX_COMMENT_LENGTH + " caractères.");
            return "redirect:/images";
        }

        try {
            IdentifiantPhoto identifiant = photoService.trouverIdentifiant(filename);
            if (identifiant == null) {
                redirectAttributes.addFlashAttribute("error", "Image introuvable : " + filename);
                return "redirect:/images";
            }
            photoService.ajouterCommentaire(text, identifiant);
            redirectAttributes.addFlashAttribute("message", "Commentaire ajouté sur " + filename + ".");
        } catch (DataAccessException e) {
            redirectAttributes.addFlashAttribute("error", "Le commentaire n'a pas pu être enregistré en base.");
        }
        return "redirect:/images";
    }
}
