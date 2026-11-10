package cdad.projet.recettecuisine.persistance.commons;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

/**
 * L'heure actuelle pour toutes les dates enregistrées en base (création, modification, vue…).
 * Pourquoi tronquer : Java donne l'heure à la nanoseconde, PostgreSQL la garde à la microseconde. Sans troncature,
 * la date renvoyée juste après un POST (nanosecondes) diffère de la même date relue plus tard (microsecondes).
 */
public final class Horodatage {
    private Horodatage() {}

    public static Instant maintenant() {
        return Instant.now().truncatedTo(ChronoUnit.MICROS);
    }
}
