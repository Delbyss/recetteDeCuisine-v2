package cdad.projet.recettecuisine.persistance.enums;

/** Liste fermée des formats réellement décodés et réencodés ; aucune entrée SVG/GIF. */
public enum TypeImage {
    JPEG("jpg", "image/jpeg"),
    PNG("png", "image/png");

    private final String extension;
    private final String mediaType;

    TypeImage(String extension, String mediaType) { this.extension = extension; this.mediaType = mediaType; }
    public String getExtension() { return extension; }
    public String getMediaType() { return mediaType; }
}
