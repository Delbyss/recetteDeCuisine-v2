package cdad.projet.recettecuisine.service;

import cdad.projet.recettecuisine.auth.identite.PersonneUserDetailsService;
import cdad.projet.recettecuisine.persistance.entities.Personne;
import cdad.projet.recettecuisine.persistance.repositories.PersonneRepository;
import cdad.projet.recettecuisine.service.commons.AbstractService;
import cdad.projet.recettecuisine.service.commons.exceptions.KnownConflict;

import org.springframework.stereotype.Service;

@Service
public class PersonneServiceImpl extends AbstractService<Personne, Long, PersonneRepository> implements PersonneService {
    public PersonneServiceImpl(PersonneRepository repository, ResourcePermissions permissions) {
        super(repository, permissions);
    }

    @Override
    protected void prepareSave(Personne personne) {
        String mail = PersonneUserDetailsService.normalizeMail(personne.getAdresseMail());
        personne.setAdresseMail(mail);
        boolean used = personne.getId() == null ? repository.existsByAdresseMail(mail)
                : repository.existsByAdresseMailAndIdNot(mail, personne.getId());
        if (used) throw KnownConflict.MAIL.exception();
    }
}
