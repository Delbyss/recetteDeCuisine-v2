package cdad.projet.recettecuisine.service;

import cdad.projet.recettecuisine.auth.identite.CurrentPersonne;
import cdad.projet.recettecuisine.auth.identite.PersonneUserDetailsService;
import cdad.projet.recettecuisine.persistance.entities.Personne;
import cdad.projet.recettecuisine.persistance.repositories.PersonneRepository;
import cdad.projet.recettecuisine.service.commons.AbstractService;
import cdad.projet.recettecuisine.service.img.ImgService;
import cdad.projet.recettecuisine.service.commons.exceptions.KnownConflict;

import org.springframework.stereotype.Service;

@Service
public class PersonneServiceImpl extends AbstractService<Personne, Long, PersonneRepository> implements PersonneService {
    private final ImgService images;

    public PersonneServiceImpl(PersonneRepository repository, CurrentPersonne currentPersonne, ImgService images) {
        super(repository, currentPersonne);
        this.images = images;
    }

    /** Seule la personne elle-même modifie ou supprime son profil (à l'inscription, id null : pas de contrôle). */
    @Override
    protected Long proprietaire(Personne personne) { return personne.getId(); }

    @Override
    protected void prepareSave(Personne personne) {
        images.requireUtilisable(personne.getImg()); // à l'inscription : seulement une image par défaut
        String mail = PersonneUserDetailsService.normalizeMail(personne.getAdresseMail());
        personne.setAdresseMail(mail);
        boolean used = personne.getId() == null ? repository.existsByAdresseMail(mail)
                : repository.existsByAdresseMailAndIdNot(mail, personne.getId());
        if (used) throw KnownConflict.MAIL.exception();
    }
}
