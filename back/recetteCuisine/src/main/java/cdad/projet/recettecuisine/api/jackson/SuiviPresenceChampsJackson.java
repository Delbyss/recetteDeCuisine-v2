package cdad.projet.recettecuisine.api.jackson;

import cdad.projet.recettecuisine.api.dtos.commons.SuiviPresenceChamps;

import java.util.ArrayList;
import java.util.List;
import tools.jackson.core.JsonParser;
import tools.jackson.databind.BeanDescription;
import tools.jackson.databind.DeserializationConfig;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.deser.BeanDeserializerBuilder;
import tools.jackson.databind.deser.SettableBeanProperty;
import tools.jackson.databind.deser.ValueDeserializerModifier;

/**
 * Pendant la lecture JSON → DTO, inscrit chaque champ lu dans la liste du DTO ({@link SuiviPresenceChamps}).
 * Un champ envoyé à {@code null} est inscrit aussi ; un champ absent ne l'est pas.
 * Récursif sans code en plus : un objet imbriqué {@link SuiviPresenceChamps} est lu par le même mécanisme.
 * Ne concerne que les classes qui implémentent {@link SuiviPresenceChamps} ; les autres DTO sont lus normalement.
 */
public final class SuiviPresenceChampsJackson extends ValueDeserializerModifier {

    @Override
    public BeanDeserializerBuilder updateBuilder(DeserializationConfig config, BeanDescription.Supplier bean,
            BeanDeserializerBuilder builder) {
        if (!SuiviPresenceChamps.class.isAssignableFrom(bean.getBeanClass())) return builder;
        List<SettableBeanProperty> proprietes = new ArrayList<>();
        builder.getProperties().forEachRemaining(proprietes::add);
        // Chaque propriété est enveloppée : même lecture qu'avant, puis inscription du nom.
        proprietes.forEach(propriete -> builder.addOrReplaceProperty(new ProprieteNotee(propriete), true));
        return builder;
    }

    /** Propriété Jackson d'origine + inscription du champ une fois sa valeur posée. */
    private static final class ProprieteNotee extends SettableBeanProperty.Delegating {
        ProprieteNotee(SettableBeanProperty origine) { super(origine); }

        @Override
        protected SettableBeanProperty withDelegate(SettableBeanProperty origine) { return new ProprieteNotee(origine); }

        @Override
        public void deserializeAndSet(JsonParser parser, DeserializationContext context, Object dto) {
            super.deserializeAndSet(parser, context, dto);
            ((SuiviPresenceChamps) dto).noterEnvoye(getName());
        }

        @Override
        public Object deserializeSetAndReturn(JsonParser parser, DeserializationContext context, Object dto) {
            Object resultat = super.deserializeSetAndReturn(parser, context, dto);
            ((SuiviPresenceChamps) dto).noterEnvoye(getName());
            return resultat;
        }
    }
}
