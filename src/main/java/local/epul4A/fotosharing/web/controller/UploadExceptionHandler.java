package local.epul4a.fotosharing.controller;

import java.util.Map;

import local.epul4a.fotosharing.exception.PhotoBusinessException;
import local.epul4a.fotosharing.exception.PhotoTechnicalException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Traite les erreurs de téléchargement et les exceptions photo non interceptées par les actions. */
@ControllerAdvice
public class UploadExceptionHandler {
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public String fileTooLarge(RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute("error", "Fichier trop volumineux (10 Mo maximum).");
        return "redirect:/images/new";
    }

    @ExceptionHandler(PhotoBusinessException.class)
    public ResponseEntity<Map<String, String>> businessError(PhotoBusinessException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("error", e.getMessage()));
    }

    @ExceptionHandler(PhotoTechnicalException.class)
    public ResponseEntity<Map<String, String>> technicalError(PhotoTechnicalException e) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("error", "Une erreur technique est survenue."));
    }
}