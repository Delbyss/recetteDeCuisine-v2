package cdad.projet.recettecuisine.auth.config;

import java.util.List;

/**
 * Exceptions aux règles d'accès par défaut (GET public, écriture connectée).
 * Source unique : lue par {@link ApiSecurityConfig} pour bloquer, et par la doc OpenAPI pour afficher le cadenas.
 * Motifs au format Spring ({@code *} = un segment, {@code **} = la suite du chemin).
 */
public final class RoutesSecurite {
    /** GET réservés aux connectés ; les autres GET {@code /api/v1/**} sont publics. */
    public static final List<String> GET_PROTEGES = List.of(
            "/api/v1/auth/me/", "/api/v1/consultations/**", "/api/v1/favoris/**", "/api/v1/recettes/*/favori/");

    /** POST ouverts à tous ; les autres écritures exigent d'être connecté. */
    public static final List<String> POST_PUBLICS = List.of(
            "/api/v1/personnes/", "/api/v1/auth/login/", "/api/v1/auth/refresh/", "/api/v1/auth/logout/");

    private RoutesSecurite() {}
}
