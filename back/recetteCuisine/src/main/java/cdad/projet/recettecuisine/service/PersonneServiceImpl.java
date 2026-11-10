package cdad.projet.recettecuisine.service;

import cdad.projet.recettecuisine.auth.identite.CurrentPersonne;
import cdad.projet.recettecuisine.auth.identite.PersonneUserDetailsService;
import cdad.projet.recettecuisine.persistance.entities.Personne;
import cdad.projet.recettecuisine.persistance.repositories.PersonneRepository;
import cdad.projet.recettecuisine.service.commons.AbstractService;
import cdad.projet.recettecuisine.service.img.ImgService;
import cdad.projet.recettecuisine.service.commons.exceptions.KnownConflict;
import cdad.projet.recettecuisine.service.commons.exceptions.NotImplementedException;

import java.util.function.Consumer;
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

    /**
     * Mail et pseudo uniques (le pseudo sans tenir compte de la casse). Espaces autour du pseudo retirés avant le
     * contrôle : sinon « Bob » et « Bob » suivi d'un espace seraient deux pseudos différents, identiques à l'écran.
     */
    @Override
    protected void prepareSave(Personne personne) {
        images.requireUtilisable(personne.getImg()); // à l'inscription : seulement une image par défaut
        String mail = PersonneUserDetailsService.normalizeMail(personne.getAdresseMail());
        personne.setAdresseMail(mail);
        boolean nouvelle = personne.getId() == null;
        if (nouvelle ? repository.existsByAdresseMail(mail) : repository.existsByAdresseMailAndIdNot(mail, personne.getId())) {
            throw KnownConflict.MAIL.exception();
        }
        String pseudo = personne.getPseudo() == null ? null : personne.getPseudo().strip();
        personne.setPseudo(pseudo);
        if (nouvelle ? repository.existsByPseudoIgnoreCase(pseudo) : repository.existsByPseudoIgnoreCaseAndIdNot(pseudo, personne.getId())) {
            throw KnownConflict.PSEUDO.exception();
        }
    }

    /** Le mail sert d'identifiant de connexion : le changer n'est pas disponible dans ce TP (501). */
    @Override
    protected Consumer<Personne> prepareUpdate(Personne current) {
        String mail = current.getAdresseMail();
        return updated -> {
            if (!mail.equals(PersonneUserDetailsService.normalizeMail(updated.getAdresseMail()))) {
                throw new NotImplementedException("Le changement d'adresse mail n'est pas disponible.");
            }
        };
    }
}
