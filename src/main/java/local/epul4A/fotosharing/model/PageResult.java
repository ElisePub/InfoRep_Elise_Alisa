package local.epul4a.fotosharing.model;

import java.util.List;

/**
 * Une page d'une liste plus longue.
 *
 * @param content    éléments de la page courante
 * @param page       numéro de la page courante (commence à 0)
 * @param size       nombre maximum d'éléments par page
 * @param totalItems nombre total d'éléments, toutes pages confondues
 */
public record PageResult<T>(List<T> content, int page, int size, long totalItems) {

    /** Découpe une liste complète ; un numéro de page trop grand renvoie la dernière page. */
    public static <T> PageResult<T> of(List<T> all, int page, int size) {
        int safeSize = Math.max(1, size);
        int lastPage = Math.max(0, (all.size() - 1) / safeSize);
        int safePage = Math.min(Math.max(0, page), lastPage);
        int from = safePage * safeSize;
        int to = Math.min(from + safeSize, all.size());
        return new PageResult<>(List.copyOf(all.subList(from, to)), safePage, safeSize, all.size());
    }

    public int totalPages() {
        return (int) Math.max(1, (totalItems + size - 1) / size);
    }

    public boolean hasPrevious() {
        return page > 0;
    }

    public boolean hasNext() {
        return page + 1 < totalPages();
    }
}
