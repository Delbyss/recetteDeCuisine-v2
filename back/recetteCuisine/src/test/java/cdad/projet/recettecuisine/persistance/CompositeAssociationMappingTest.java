package cdad.projet.recettecuisine.persistance;

import cdad.projet.recettecuisine.persistance.entities.associations.Avis;
import cdad.projet.recettecuisine.persistance.repositories.associations.AvisRepository;
import cdad.projet.recettecuisine.persistance.commons.CompositeId2Long;
import cdad.projet.recettecuisine.persistance.entities.associations.Consultation;
import cdad.projet.recettecuisine.persistance.repositories.associations.ConsultationRepository;
import cdad.projet.recettecuisine.persistance.entities.recette.Etape;
import cdad.projet.recettecuisine.persistance.repositories.recette.EtapeRepository;
import cdad.projet.recettecuisine.persistance.entities.Img;
import cdad.projet.recettecuisine.persistance.repositories.ImgRepository;
import cdad.projet.recettecuisine.persistance.entities.recette.Ingredient;
import cdad.projet.recettecuisine.persistance.repositories.recette.IngredientRepository;
import cdad.projet.recettecuisine.persistance.entities.Personne;
import cdad.projet.recettecuisine.persistance.repositories.PersonneRepository;
import cdad.projet.recettecuisine.persistance.entities.recette.Recette;
import cdad.projet.recettecuisine.persistance.repositories.recette.RecetteRepository;
import cdad.projet.recettecuisine.persistance.entities.associations.RecetteTag;
import cdad.projet.recettecuisine.persistance.repositories.associations.RecetteTagRepository;
import cdad.projet.recettecuisine.auth.refresh.RefreshToken;
import cdad.projet.recettecuisine.auth.refresh.RefreshTokenRepository;
import cdad.projet.recettecuisine.persistance.entities.recette.Tag;
import cdad.projet.recettecuisine.persistance.repositories.recette.TagRepository;
import cdad.projet.recettecuisine.persistance.entities.recette.Ustensile;
import cdad.projet.recettecuisine.persistance.repositories.recette.UstensileRepository;

import java.util.Set;
import java.util.stream.Collectors;
import org.hibernate.boot.MetadataSources;
import org.hibernate.boot.registry.StandardServiceRegistryBuilder;
import org.hibernate.engine.jdbc.connections.internal.UserSuppliedConnectionProviderImpl;
import org.hibernate.mapping.Column;
import org.hibernate.mapping.Table;
import org.junit.jupiter.api.Test;
import org.springframework.data.jpa.repository.support.JpaRepositoryFactory;

import static org.junit.jupiter.api.Assertions.*;

/** Vérification Hibernate hors ligne : aucun contexte Spring ni connexion à la base. */
class CompositeAssociationMappingTest {
    @Test
    void associationPrimaryKeysAreExactlyTheirForeignKeys() {
        var registry = new StandardServiceRegistryBuilder()
                .applySetting("hibernate.dialect", "org.hibernate.dialect.PostgreSQLDialect")
                .applySetting("hibernate.boot.allow_jdbc_metadata_access", false)
                .applySetting("hibernate.connection.provider_class", UserSuppliedConnectionProviderImpl.class)
                .applySetting("hibernate.hbm2ddl.auto", "none")
                .build();
        try {
            var sources = new MetadataSources(registry);
            for (Class<?> entity : new Class<?>[]{Personne.class, Recette.class, Img.class,
                    Ingredient.class, Etape.class, Ustensile.class, Tag.class,
                    RecetteTag.class, Avis.class, Consultation.class, RefreshToken.class}) {
                sources.addAnnotatedClass(entity);
            }
            var metadata = sources.buildMetadata();
            // Initialise aussi le modèle runtime sans créer ni modifier de schéma.
            try (var sessionFactory = metadata.buildSessionFactory()) {
                assertNotNull(sessionFactory);
                assertAssociationTable(metadata.getEntityBinding(RecetteTag.class.getName()).getTable(),
                        Set.of("recette_id", "tag_id"));
                assertAssociationTable(metadata.getEntityBinding(Avis.class.getName()).getTable(),
                        Set.of("personne_id", "recette_id"));
                assertAssociationTable(metadata.getEntityBinding(Consultation.class.getName()).getTable(),
                        Set.of("personne_id", "recette_id"));
                try (var entityManager = sessionFactory.createEntityManager()) {
                    var factory = new JpaRepositoryFactory(entityManager);
                    for (Class<?> repository : new Class<?>[]{PersonneRepository.class, RecetteRepository.class,
                            ImgRepository.class, IngredientRepository.class, EtapeRepository.class,
                            UstensileRepository.class, TagRepository.class, RecetteTagRepository.class,
                            AvisRepository.class, ConsultationRepository.class, RefreshTokenRepository.class}) {
                        assertNotNull(factory.getRepository(repository));
                    }
                    for (Class<?> entity : new Class<?>[]{Personne.class, Recette.class, Img.class,
                            Ingredient.class, Etape.class, Ustensile.class, Tag.class}) {
                        assertEquals(Long.class, metadata.getEntityBinding(entity.getName())
                                .getIdentifier().getType().getReturnedClass());
                    }
                    assertEquals(CompositeId2Long.class, factory.getEntityInformation(RecetteTag.class).getIdType());
                    assertEquals(CompositeId2Long.class, factory.getEntityInformation(Avis.class).getIdType());
                    assertEquals(CompositeId2Long.class, factory.getEntityInformation(Consultation.class).getIdType());
                }
            }
        } finally {
            StandardServiceRegistryBuilder.destroy(registry);
        }
    }

    private static void assertAssociationTable(Table table, Set<String> expected) {
        assertEquals(expected, table.getPrimaryKey().getColumns().stream()
                .map(Column::getName).collect(Collectors.toSet()));
        Set<String> columns = table.getColumns().stream().map(Column::getName).collect(Collectors.toSet());
        assertFalse(columns.contains("id"));
        assertFalse(columns.contains("cle1"));
        assertFalse(columns.contains("cle2"));
        assertTrue(columns.contains("version"));
        assertEquals(2, table.getForeignKeyCollection().size());
        assertEquals(expected, table.getForeignKeyCollection().stream()
                .flatMap(foreignKey -> foreignKey.getColumns().stream())
                .map(Column::getName).collect(Collectors.toSet()));
    }

    @Test
    void identityAndNewStateDoNotDependOnAGeneratedId() {
        var first = new RecetteTag();
        var second = new RecetteTag();
        assertTrue(first.isNew());
        assertNotEquals(first, second);
        first.getId().setCle1(12L);
        second.getId().setCle1(12L);
        assertNotEquals(first, second);
        int hashBefore = first.hashCode();
        first.getId().setCle2(34L);
        second.getId().setCle2(34L);
        assertEquals(first, second);
        assertEquals(hashBefore, first.hashCode());
        assertTrue(first.isNew());
        first.setVersion(0L);
        assertFalse(first.isNew());

        var avis = new Avis();
        var id = new CompositeId2Long();
        id.setCle1(12L);
        id.setCle2(34L);
        avis.setId(id);
        assertNotEquals(first, avis);
    }
}
