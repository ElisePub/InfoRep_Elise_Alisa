package local.epul4a.fotosharing.controller;

// Contrôleur désactivé en attendant qu'il soit complété : décommenter tout le fichier pour le réactiver,
// ainsi que le lien « Partagées avec moi » (fragments/layout.html) et le bloc « Partager » (images.html).
// SharingService reste actif : il n'est simplement plus appelé.

//
// import java.util.Arrays;
// import java.util.List;
// import java.util.Locale;
//
// import local.epul4a.fotosharing.domain.PermissionLevel;
// import local.epul4a.fotosharing.model.PageResult;
// import local.epul4a.fotosharing.model.SharedPhoto;
// import local.epul4a.fotosharing.service.SharingException;
// import local.epul4a.fotosharing.service.SharingService;
// import org.springframework.dao.DataAccessException;
// import org.springframework.stereotype.Controller;
// import org.springframework.ui.Model;
// import org.springframework.web.bind.annotation.GetMapping;
// import org.springframework.web.bind.annotation.PostMapping;
// import org.springframework.web.bind.annotation.RequestMapping;
// import org.springframework.web.bind.annotation.RequestParam;
// import org.springframework.web.servlet.mvc.support.RedirectAttributes;
//
// @Controller
// @RequestMapping("/sharing")
// public class SharingController {
//     /**
//      * Utilisateur courant. TODO : le remplacer par l'utilisateur connecté
//      * quand l'authentification (Spring Security) sera en place.
//      */
//     private static final String CURRENT_USER = "demo";
//
//     private static final int DEFAULT_PAGE_SIZE = 12;
//     private static final int MAX_PAGE_SIZE = 50;
//
//     private final SharingService sharing;
//
//     public SharingController(SharingService sharing) {
//         this.sharing = sharing;
//     }
//
//     /** Photos partagées avec l'utilisateur courant, paginées : GET /sharing?page=0&size=12. */
//     @GetMapping
//     public String getUserSharedPictures(@RequestParam(defaultValue = "0") int page,
//                                         @RequestParam(defaultValue = "" + DEFAULT_PAGE_SIZE) int size,
//                                         Model model) {
//         int safeSize = Math.min(Math.max(1, size), MAX_PAGE_SIZE);
//         try {
//             PageResult<SharedPhoto> result = sharing.sharedWith(CURRENT_USER, page, safeSize);
//             model.addAttribute("photos", result.content());
//             model.addAttribute("page", result);
//         } catch (DataAccessException e) {
//             model.addAttribute("photos", List.of());
//             model.addAttribute("page", new PageResult<SharedPhoto>(List.of(), 0, safeSize, 0));
//             model.addAttribute("error", "Les partages n'ont pas pu être lus en base.");
//         }
//         return "sharing";
//     }
//
//     /** Partage une photo de l'utilisateur courant : POST /sharing (filename, username, permission). */
//     @PostMapping
//     public String sharePicture(@RequestParam String filename,
//                                @RequestParam String username,
//                                @RequestParam(defaultValue = "READ") String permission,
//                                RedirectAttributes redirectAttributes) {
//         String target = username.strip();
//         if (target.isEmpty()) {
//             redirectAttributes.addFlashAttribute("error", "Indiquez le nom de l'utilisateur.");
//             return "redirect:/images";
//         }
//         PermissionLevel level = parsePermission(permission);
//         if (level == null) {
//             redirectAttributes.addFlashAttribute("error", "Droit invalide : " + permission
//                     + " (valeurs acceptées : " + Arrays.toString(PermissionLevel.values()) + ").");
//             return "redirect:/images";
//         }
//
//         try {
//             sharing.share(CURRENT_USER, filename, target, level);
//             redirectAttributes.addFlashAttribute("message",
//                     "Image " + filename + " partagée avec " + target + " (" + level + ").");
//         } catch (SharingException e) {
//             redirectAttributes.addFlashAttribute("error", e.getMessage());
//         } catch (DataAccessException e) {
//             redirectAttributes.addFlashAttribute("error", "Le partage n'a pas pu être enregistré en base.");
//         }
//         return "redirect:/images";
//     }
//
//     /**
//      * Retire un partage : POST /sharing/revoke (filename, username).
//      * POST et non DELETE, car un formulaire HTML ne sait envoyer que GET et POST.
//      */
//     @PostMapping("/revoke")
//     public String revokeSharing(@RequestParam String filename,
//                                 @RequestParam String username,
//                                 RedirectAttributes redirectAttributes) {
//         String target = username.strip();
//         try {
//             if (sharing.revoke(CURRENT_USER, filename, target)) {
//                 redirectAttributes.addFlashAttribute("message",
//                         "Partage de " + filename + " avec " + target + " retiré.");
//             } else {
//                 redirectAttributes.addFlashAttribute("error",
//                         "Aucun partage de " + filename + " avec " + target + ".");
//             }
//         } catch (DataAccessException e) {
//             redirectAttributes.addFlashAttribute("error", "Le partage n'a pas pu être retiré en base.");
//         }
//         return "redirect:/images";
//     }
//
//     /** Convertit "read", "READ"… en PermissionLevel ; null si la valeur n'existe pas dans l'enum. */
//     private static PermissionLevel parsePermission(String value) {
//         try {
//             return PermissionLevel.valueOf(value.strip().toUpperCase(Locale.ROOT));
//         } catch (IllegalArgumentException e) {
//             return null;
//         }
//     }
// }
