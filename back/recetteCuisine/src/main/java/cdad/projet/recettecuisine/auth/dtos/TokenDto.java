package cdad.projet.recettecuisine.auth.dtos;

import java.time.Instant;

/** Le refresh HttpOnly n'est volontairement pas exposé à JavaScript dans le JSON. */
public record TokenDto(String accessToken, String tokenType, Instant expiresAt) {}
