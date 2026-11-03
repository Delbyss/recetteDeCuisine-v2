package cdad.projet.recettecuisine.service;

import cdad.projet.recettecuisine.service.commons.exceptions.ConflictException;
import cdad.projet.recettecuisine.auth.identite.CurrentPersonne;
import cdad.projet.recettecuisine.persistance.entities.Img;
import cdad.projet.recettecuisine.persistance.repositories.ImgRepository;
import cdad.projet.recettecuisine.service.img.ImgServiceImpl;
import cdad.projet.recettecuisine.service.img.LocalImageStorage;

import java.sql.SQLException;
import java.util.Optional;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** Contrôle de suppression et traduction ciblée des FK, sans BDD ni fichier réel. */
class ImgServiceDeletionTest {
    private ImgRepository repository;
    private ResourcePermissions permissions;
    private LocalImageStorage storage;
    private ImgServiceImpl service;
    private Img image;

    @BeforeEach
    void setup() {
        repository = mock(ImgRepository.class);
        permissions = mock(ResourcePermissions.class);
        storage = mock(LocalImageStorage.class);
        service = new ImgServiceImpl(repository, permissions, mock(CurrentPersonne.class), storage);
        image = new Img(); image.setId(42L); image.setCleFichier("image.png");
        when(repository.findById(42L)).thenReturn(Optional.of(image));
    }

    @Test
    void referencedImageIsRejectedEvenWhenItIsNotPublic() {
        assertFalse(image.isPublicAccessible());
        when(repository.isReferenced(42L)).thenReturn(true);
        assertEquals("Cette image est encore utilisée par un profil ou une recette.",
                assertThrows(ConflictException.class, () -> service.deleteById(42L)).getMessage());
        verify(repository, never()).delete(any(Img.class));
        verify(repository, never()).flush();
        verifyNoInteractions(storage);
    }

    @Test
    void unusedImageIsDeletedAndFlushedBeforeSchedulingFileCleanup() {
        service.deleteById(42L);
        var order = inOrder(permissions, repository, storage);
        order.verify(permissions).checkRead(image);
        order.verify(permissions).checkWrite(image);
        order.verify(repository).isReferenced(42L);
        order.verify(repository).delete(image);
        order.verify(repository).flush();
        order.verify(storage).deleteAfterCommit("image.png");
    }

    @Test
    void authorizationIsCheckedBeforeLookingForReferencesOrDeletingAnything() {
        doThrow(new AccessDeniedException("Interdit")).when(permissions).checkWrite(image);
        assertThrows(AccessDeniedException.class, () -> service.deleteById(42L));
        verify(repository, never()).isReferenced(anyLong());
        verify(repository, never()).delete(any(Img.class));
        verifyNoInteractions(storage);
    }

    @Test
    void knownForeignKeyRacesBecomeConflictsWithoutSchedulingFileDeletion() {
        for (String name : new String[]{"fk_personnes_img", "fk_recettes_img"}) {
            var error = constraintFailure(name);
            doThrow(error).when(repository).flush();
            var conflict = assertThrows(ConflictException.class, () -> service.deleteById(42L));
            assertEquals("Cette image est encore utilisée par un profil ou une recette.", conflict.getMessage());
            assertSame(error, conflict.getCause());
        }
        verifyNoInteractions(storage);
    }

    @Test
    void unknownIntegrityFailuresRemainTechnicalAndPreserveTheFile() {
        for (String name : new String[]{"contrainte_inconnue", null}) {
            var error = constraintFailure(name);
            doThrow(error).when(repository).flush();
            assertSame(error, assertThrows(DataIntegrityViolationException.class, () -> service.deleteById(42L)));
        }
        verifyNoInteractions(storage);
    }

    private static DataIntegrityViolationException constraintFailure(String name) {
        return new DataIntegrityViolationException("SECRET SQL",
                new ConstraintViolationException("SECRET SQL", new SQLException("SECRET JDBC"), name));
    }
}
