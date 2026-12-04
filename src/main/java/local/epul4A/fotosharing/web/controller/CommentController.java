package local.epul4a.fotosharing.controller;

import local.epul4a.fotosharing.exception.PhotoBusinessException;
import local.epul4a.fotosharing.service.PhotoService;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Commentaires d'une photo : /images/{filename}/comments. La logique est dans PhotoService. */
@Controller
@RequestMapping("/images/{filename:.+}/comments")
public class CommentController {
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
        try {
            photoService.ajouterCommentaire(filename, commentaire);
            redirectAttributes.addFlashAttribute("message", "Commentaire ajouté sur " + filename + ".");
        } catch (PhotoBusinessException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        } catch (DataAccessException e) {
            redirectAttributes.addFlashAttribute("error", "Le commentaire n'a pas pu être enregistré en base.");
        }
        return "redirect:/images";
    }
}
