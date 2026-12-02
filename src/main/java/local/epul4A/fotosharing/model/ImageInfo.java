package local.epul4a.fotosharing.model;

/** Une image de la galerie : nom du fichier stocké et taille en octets. */
public record ImageInfo(String name, long sizeBytes) {
    /** Taille en Ko, arrondie au-dessus, pour l'affichage. */
    public long sizeKb() {
        return (sizeBytes + 1023) / 1024;
    }
}
