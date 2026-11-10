package cdad.projet.recettecuisine.utils.copiecontraintes;

import java.lang.annotation.*;

/**
 * Posé par {@link MoteurCopieContraintes} sur la classe d'un DTO après copie ; relu au démarrage
 * par {@link VerificationCopieDemarrage}. Son absence signifie qu'une compilation IDE a écrasé la copie.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@interface TamponCopieDto {
    /** {@link MoteurCopieContraintes#VERSION} au moment de la copie : un moteur modifié impose une nouvelle copie. */
    int version();

    /** SHA-256 du bytecode des sources et des parents du DTO : détecte une source recompilée seule. */
    String empreinte();

    /**
     * Annotations attendues, au format {@code membre|descripteur}, ou {@code membre|chemin|descripteur} pour un élément
     * ({@code ingredients|0;|…NotNull;}) ; un getter est noté avec ses parenthèses ({@code getNom()}, {@code isActif()}).
     */
    String[] annotations();
}
