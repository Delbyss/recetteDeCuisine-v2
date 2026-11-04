package cdad.projet.recettecuisine.persistance.enums;

import java.util.Arrays;
import java.util.Optional;

/**
 * Liste fermée des formats acceptés : la seule déclaration. Un format est reconnu par ses premiers octets
 * (signature), pas par le nom ni le type annoncés par le client ; il est ensuite décodé et réencodé (ImageSanitizer).
 * Ajouter un format ici suppose que Java sache le lire et l'écrire (ImageIO) ; aucune entrée SVG/GIF.
 */
public enum TypeImage {
    JPEG("jpg", "image/jpeg", false, 0xFF, 0xD8, 0xFF),
    PNG("png", "image/png", true, 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A);

    private final String extension;
    private final String mediaType;
    private final boolean transparence;
    private final byte[] signature;

    TypeImage(String extension, String mediaType, boolean transparence, int... signature) {
        this.extension = extension;
        this.mediaType = mediaType;
        this.transparence = transparence;
        this.signature = new byte[signature.length];
        for (int i = 0; i < signature.length; i++) this.signature[i] = (byte) signature[i];
    }

    public String getExtension() { return extension; }

    public String getMediaType() { return mediaType; }

    /** Le format garde-t-il la transparence (sinon les pixels transparents sont aplatis) ? */
    public boolean hasTransparence() { return transparence; }

    /** Le format dont la signature ouvre ces octets, s'il est accepté. */
    public static Optional<TypeImage> detecter(byte[] octets) {
        return Arrays.stream(values())
                .filter(type -> octets.length >= type.signature.length
                        && Arrays.equals(type.signature, Arrays.copyOf(octets, type.signature.length)))
                .findFirst();
    }
}
