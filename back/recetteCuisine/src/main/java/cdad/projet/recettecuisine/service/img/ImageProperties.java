package cdad.projet.recettecuisine.service.img;

import java.nio.file.Path;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.util.unit.DataSize;

/** Réglages des images (application.yaml, app.images) : dossier de stockage et limites des fichiers. */
@ConfigurationProperties("app.images")
public record ImageProperties(@DefaultValue(".data/images") Path directory,
        @DefaultValue("5MB") DataSize maxSize, @DefaultValue("4096") int maxDimension,
        @DefaultValue("12000000") long maxPixels) {
    public ImageProperties {
        if (directory == null || maxSize == null || maxSize.toBytes() < 1 || maxSize.toBytes() > Integer.MAX_VALUE - 1
                || maxDimension < 1 || maxPixels < 1) throw new IllegalArgumentException("Configuration des images invalide.");
    }
}
