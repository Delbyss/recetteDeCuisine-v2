package cdad.projet.recettecuisine.persistance.commons;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Transient;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

/** Clé réutilisable à deux Long ; chaque association fournit le nom réel des colonnes. */
@Embeddable
@Getter
@Setter
@NoArgsConstructor
@EqualsAndHashCode
@ToString
public class CompositeId2Long implements CompositeIdentifier {
    @Column(name = "cle1", nullable = false)
    private Long cle1;

    @Column(name = "cle2", nullable = false)
    private Long cle2;

    @Override
    @Transient
    public boolean isComplete() {
        return cle1 != null && cle2 != null;
    }
}
