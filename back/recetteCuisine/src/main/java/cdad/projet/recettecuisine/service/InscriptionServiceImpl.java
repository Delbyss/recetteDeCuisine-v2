package cdad.projet.recettecuisine.service;

import cdad.projet.recettecuisine.api.dtos.personne.PersonneInscriptionDto;
import cdad.projet.recettecuisine.api.mappers.PersonneMapper;
import cdad.projet.recettecuisine.api.mappers.commons.EntityReferences;
import cdad.projet.recettecuisine.persistance.entities.Personne;
import cdad.projet.recettecuisine.service.commons.exceptions.BadRequestException;

import java.nio.charset.StandardCharsets;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class InscriptionServiceImpl implements InscriptionService {
    private final PersonneService personnes;
    private final PersonneMapper mapper;
    private final EntityReferences references;
    private final PasswordEncoder passwords;

    public InscriptionServiceImpl(PersonneService personnes, PersonneMapper mapper,
            EntityReferences references, PasswordEncoder passwords) {
        this.personnes = personnes;
        this.mapper = mapper;
        this.references = references;
        this.passwords = passwords;
    }

    /** Enregistre uniquement le hachage, dans la transaction de createWith ; sans imgId, pas d'image. */
    @Override
    public Personne inscrire(PersonneInscriptionDto request) {
        String password = request.getMotDePasse();
        if (password == null || password.isBlank() || password.length() < 8) {
            throw new BadRequestException("Le mot de passe doit contenir au moins 8 caractères et ne pas être blanc.");
        }
        // BCrypt limite l'entrée à 72 octets, ce qui diffère des caractères pour les accents/emoji.
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new BadRequestException("Le mot de passe dépasse la limite de 72 octets en UTF-8.");
        }
        return personnes.createWith(() -> {
            Personne personne = mapper.toEntity(request, references);
            personne.setMotDePasse(passwords.encode(password));
            return personne;
        });
    }
}
