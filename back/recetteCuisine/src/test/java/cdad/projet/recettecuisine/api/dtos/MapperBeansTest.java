package cdad.projet.recettecuisine.api.dtos;

import cdad.projet.recettecuisine.api.dtos.recette.tag.TagEcritureDto;
import cdad.projet.recettecuisine.api.mappers.recette.TagMapper;

import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import static org.junit.jupiter.api.Assertions.*;

/** Les mappers sans référence sont instanciables sans contexte ; les autres sont testés avec Spring. */
class MapperBeansTest {
    @Test
    void tagMapperCopiesOnlyItsWritableScalar() {
        var mapper = Mappers.getMapper(TagMapper.class);
        var dto = new TagEcritureDto();
        dto.setNom("rapide");
        var entity = mapper.toEntity(dto, null);
        assertEquals("rapide", entity.getNom());
        assertNull(entity.getId());
        assertNull(entity.getVersion());
        assertEquals("rapide", mapper.toDto(entity).getNom());
    }
}
