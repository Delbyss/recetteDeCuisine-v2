package cdad.projet.recettecuisine.auth;

import cdad.projet.recettecuisine.auth.identite.CurrentPersonne;

import cdad.projet.recettecuisine.persistance.entities.associations.Avis;
import cdad.projet.recettecuisine.persistance.entities.associations.Consultation;
import cdad.projet.recettecuisine.persistance.entities.recette.Etape;
import cdad.projet.recettecuisine.persistance.enums.EtatRecette;
import cdad.projet.recettecuisine.persistance.entities.Img;
import cdad.projet.recettecuisine.persistance.entities.recette.Ingredient;
import cdad.projet.recettecuisine.service.commons.exceptions.NotFoundException;
import cdad.projet.recettecuisine.persistance.entities.Personne;
import cdad.projet.recettecuisine.persistance.entities.recette.Recette;
import cdad.projet.recettecuisine.service.recette.RecetteContenuUpdater;
import cdad.projet.recettecuisine.api.mappers.recette.RecetteMapper;
import cdad.projet.recettecuisine.service.recette.RecettePublication;
import cdad.projet.recettecuisine.persistance.repositories.recette.RecetteRepository;
import cdad.projet.recettecuisine.service.recette.RecetteServiceImpl;
import cdad.projet.recettecuisine.persistance.entities.associations.RecetteTag;
import cdad.projet.recettecuisine.service.ResourcePermissions;
import cdad.projet.recettecuisine.persistance.enums.RoleImage;
import cdad.projet.recettecuisine.persistance.entities.recette.Tag;
import cdad.projet.recettecuisine.persistance.entities.recette.Ustensile;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ResourcePermissionsTest {
    private CurrentPersonne current;
    private ResourcePermissions permissions;

    @BeforeEach
    void setup() {
        current = mock(CurrentPersonne.class);
        when(current.id()).thenReturn(1L);
        when(current.optionalId()).thenReturn(1L);
        when(current.reference()).thenReturn(person(1L));
        permissions = new ResourcePermissions(current);
    }

    record Pair(Object own, Object foreign) {}

    static Stream<Pair> resources() {
        return Stream.of(new Pair(person(1L), person(2L)), new Pair(recipe(1L), recipe(2L)),
                new Pair(ingredient(1L), ingredient(2L)), new Pair(step(1L), step(2L)),
                new Pair(utensil(1L), utensil(2L)), new Pair(link(1L), link(2L)),
                new Pair(review(1L), review(2L)), new Pair(view(1L), view(2L)),
                new Pair(image(1L), image(2L)));
    }

    @ParameterizedTest
    @MethodSource("resources")
    void writePoliciesCoverEveryOwnedResource(Pair resource) {
        assertDoesNotThrow(() -> permissions.checkWrite(resource.own()));
        if (resource.foreign() instanceof Img) assertThrows(NotFoundException.class, () -> permissions.checkWrite(resource.foreign()));
        else assertThrows(AccessDeniedException.class, () -> permissions.checkWrite(resource.foreign()));
    }

    @Test
    void guardsRunBeforeMutationAfterMutationForDetachedUpdatesAndOnDeletion() {
        var repository = mock(RecetteRepository.class);
        var service = new RecetteServiceImpl(repository, permissions,
                mock(cdad.projet.recettecuisine.api.mappers.recette.RecetteMapper.class),
                mock(cdad.projet.recettecuisine.service.recette.RecetteContenuUpdater.class),
                mock(cdad.projet.recettecuisine.service.recette.RecettePublication.class));
        var foreign = recipe(2L);
        foreign.setId(10L);
        when(repository.findById(10L)).thenReturn(Optional.of(foreign));
        var mutated = new AtomicBoolean();
        assertThrows(AccessDeniedException.class, () -> service.updateWith(10L, entity -> mutated.set(true)));
        assertFalse(mutated.get());
        assertThrows(AccessDeniedException.class, () -> service.deleteById(10L));
        var forged = recipe(1L); forged.setId(10L);
        assertThrows(AccessDeniedException.class, () -> service.update(forged));
        var own = recipe(1L); own.setId(10L);
        when(repository.findById(10L)).thenReturn(Optional.of(own));
        assertThrows(AccessDeniedException.class, () -> service.updateWith(10L, entity -> entity.setAuteur(person(2L))));
        verify(repository, never()).save(any());
        verify(repository, never()).delete(any(Recette.class));
    }

    @Test
    void imagesAndPrivateActivityAreNotPublicAndSystemImagesCannotBeEdited() {
        assertDoesNotThrow(() -> permissions.checkRead(view(1L)));
        assertThrows(AccessDeniedException.class, () -> permissions.checkRead(view(2L)));
        assertThrows(NotFoundException.class, () -> permissions.checkRead(image(2L)));
        var publicImage = new Img(); publicImage.setRole(RoleImage.STANDARD);
        assertDoesNotThrow(() -> permissions.checkRead(publicImage));
        assertThrows(AccessDeniedException.class, () -> permissions.checkWrite(publicImage));
        var recipe = recipe(1L); recipe.setImg(image(2L));
        assertThrows(NotFoundException.class, () -> permissions.checkReferences(recipe));
        var newcomer = person(null); newcomer.setImg(image(1L));
        assertThrows(AccessDeniedException.class, () -> permissions.checkCreate(newcomer));
        var upload = new Img(); upload.setRole(RoleImage.PERSONNELLE);
        permissions.checkCreate(upload);
        assertEquals(1L, upload.getProprietaire().getId());
    }

    @Test
    void hiddenImagesLookAbsentButPublicImagesRemainOwned() {
        var own = image(1L);
        assertDoesNotThrow(() -> permissions.checkRead(own));
        assertDoesNotThrow(() -> permissions.checkWrite(own));
        var foreign = image(2L); foreign.setId(42L);
        assertEquals("La ressource demandée est introuvable (identifiant : 42).",
                assertThrows(NotFoundException.class, () -> permissions.checkRead(foreign)).getMessage());
        when(current.optionalId()).thenReturn(null);
        assertThrows(NotFoundException.class, () -> permissions.checkRead(own));

        org.springframework.test.util.ReflectionTestUtils.setField(foreign, "publicAccessible", true);
        assertDoesNotThrow(() -> permissions.checkRead(foreign));
        when(current.optionalId()).thenReturn(1L);
        assertThrows(AccessDeniedException.class, () -> permissions.checkWrite(foreign));
        var recipe = recipe(1L); recipe.setImg(foreign);
        assertThrows(AccessDeniedException.class, () -> permissions.checkReferences(recipe));
    }

    @Test
    void anonymousWritesUnknownPoliciesAndGlobalTagEditsFailClosed() {
        when(current.id()).thenThrow(new AuthenticationCredentialsNotFoundException("Authentification nécessaire."));
        when(current.reference()).thenThrow(new AuthenticationCredentialsNotFoundException("Authentification nécessaire."));
        assertThrows(AuthenticationCredentialsNotFoundException.class, () -> permissions.checkCreate(recipe(1L)));
        assertThrows(AuthenticationCredentialsNotFoundException.class, () -> permissions.checkCreate(new Tag()));
        assertThrows(AccessDeniedException.class, () -> permissions.checkWrite(new Tag()));
        assertThrows(IllegalStateException.class, () -> permissions.checkWrite(new Object()));
    }

    private static Personne person(Long id) { var p = new Personne(); p.setId(id); return p; }
    @Test
    void onlyPublicRecipesAreReadableByOthersAndOwnersKeepEveryState() {
        for (EtatRecette etat : EtatRecette.values()) {
            var own = recipe(1L); own.setEtat(etat);
            assertDoesNotThrow(() -> permissions.checkRead(own));
            var foreign = recipe(2L); foreign.setEtat(etat);
            if (etat == EtatRecette.PUBLIC) assertDoesNotThrow(() -> permissions.checkRead(foreign));
            else assertEquals("Cette recette n'est pas disponible.",
                    assertThrows(NotFoundException.class, () -> permissions.checkRead(foreign)).getMessage());
        }
    }

    @Test
    void anonymousReadersCannotReadHiddenRecipesOrTheirContent() {
        when(current.optionalId()).thenReturn(null);
        var ingredient = ingredient(1L);
        for (EtatRecette etat : java.util.List.of(EtatRecette.PRIVE, EtatRecette.ARCHIVE)) {
            ingredient.getRecette().setEtat(etat);
            assertThrows(NotFoundException.class, () -> permissions.checkRead(ingredient));
        }
        ingredient.getRecette().setEtat(EtatRecette.PUBLIC);
        assertDoesNotThrow(() -> permissions.checkRead(ingredient));
    }

    private static Recette recipe(Long owner) {
        var r = new Recette(); r.setAuteur(person(owner)); r.setEtat(EtatRecette.PUBLIC); return r;
    }
    private static Ingredient ingredient(Long owner) { var i = new Ingredient(); i.setRecette(recipe(owner)); return i; }
    private static Etape step(Long owner) { var e = new Etape(); e.setRecette(recipe(owner)); return e; }
    private static Ustensile utensil(Long owner) { var u = new Ustensile(); u.setRecette(recipe(owner)); return u; }
    private static RecetteTag link(Long owner) { var t = new RecetteTag(); t.setRecette(recipe(owner)); return t; }
    private static Avis review(Long owner) { var a = new Avis(); a.setPersonne(person(owner)); return a; }
    private static Consultation view(Long owner) { var c = new Consultation(); c.setPersonne(person(owner)); return c; }
    private static Img image(Long owner) {
        var i = new Img(); i.setProprietaire(person(owner)); i.setRole(RoleImage.PERSONNELLE); return i;
    }
}
