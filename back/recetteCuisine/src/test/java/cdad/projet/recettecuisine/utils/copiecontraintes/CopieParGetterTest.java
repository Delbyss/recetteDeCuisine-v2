package cdad.projet.recettecuisine.utils.copiecontraintes;

import jakarta.validation.Validation;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.nio.file.Files;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.MethodNode;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Contraintes déclarées par getter, deuxième façon prévue par Bean Validation (voir {@link GetterBeanValidation}).
 * Les noms S2…S7 (côté source) et C2…C5 (côté DTO) reprennent les cas listés lors de la conception.
 */
class CopieParGetterTest extends CompilationFixture {

    @Test
    void reconnaitLesGettersCommeHibernateValidator() {
        assertEquals("titre", GetterBeanValidation.nomPropriete(methode("getTitre", "()Ljava/lang/String;", Opcodes.ACC_PUBLIC)));
        assertEquals("actif", GetterBeanValidation.nomPropriete(methode("isActif", "()Z", Opcodes.ACC_PRIVATE)));
        assertEquals("droit", GetterBeanValidation.nomPropriete(methode("hasDroit", "()Z", Opcodes.ACC_PUBLIC)));
        assertEquals("URL", GetterBeanValidation.nomPropriete(methode("getURL", "()Ljava/lang/String;", Opcodes.ACC_PUBLIC)));
        assertNull(GetterBeanValidation.nomPropriete(methode("getRien", "()V", Opcodes.ACC_PUBLIC)), "get void");
        assertNull(GetterBeanValidation.nomPropriete(methode("isActif", "()Ljava/lang/Boolean;", Opcodes.ACC_PUBLIC)), "is Boolean");
        assertNull(GetterBeanValidation.nomPropriete(methode("getTitre", "(I)Ljava/lang/String;", Opcodes.ACC_PUBLIC)), "paramètre");
        assertNull(GetterBeanValidation.nomPropriete(methode("getTitre", "()Ljava/lang/String;", Opcodes.ACC_STATIC)), "static");
        assertNull(GetterBeanValidation.nomPropriete(methode("getTitre", "()Ljava/lang/Object;", Opcodes.ACC_SYNTHETIC | Opcodes.ACC_BRIDGE)), "pont");
        assertNull(GetterBeanValidation.nomPropriete(methode("get", "()Ljava/lang/String;", Opcodes.ACC_PUBLIC)), "nom vide");
        assertEquals("isActif", GetterBeanValidation.nomGetterConseille("actif", "Z"));
        assertEquals("getId", GetterBeanValidation.nomGetterConseille("id", "Ljava/lang/Long;"));
    }

    @Test
    void cumuleAttributEtGettersDeLaSourceCommeBeanValidation() throws Exception {
        source("BaseEntite", "class BaseEntite { @NotNull protected Long id; public Long getId() { return id; } }");
        source("Entite", """
                class Entite extends BaseEntite {
                    @Size(max = 100) private String nom;                     // S5 : + getter max 50
                    @Size(max = 50) public String getNom() { return nom; }
                    @NotBlank private String code;                           // S4 : identique sur le getter
                    @NotBlank public String getCode() { return code; }
                    private String mail;                                     // S2 : règle sur le getter seulement
                    @Email public String getMail() { return mail; }
                    @Positive @Override public Long getId() { return id; }   // S6 : ajoute à BaseEntite.id
                    @AssertTrue public boolean isCoherent() { return true; } // S7 : getter seul avec règle
                    public String getCalcul() { return ""; }                 // getter seul sans règle : ignoré
                }
                """);
        source("Dto", "@CopieContraintes(Entite.class) public class Dto { public Long id; public String nom; public String code; public String mail; }");
        compile(); process();
        try (var loader = loader(); var factory = Validation.buildDefaultValidatorFactory()) {
            Class<?> dto = loader.loadClass("exemple.Dto");
            VerificationCopieDemarrage.verifier(dto);
            assertEquals(2, dto.getDeclaredField("nom").getAnnotationsByType(Size.class).length);
            assertEquals(1, dto.getDeclaredField("code").getAnnotationsByType(NotBlank.class).length);
            Object valeur = dto.getConstructor().newInstance();
            dto.getField("id").set(valeur, -5L);
            dto.getField("nom").set(valeur, "x".repeat(80));
            dto.getField("code").set(valeur, " ");
            dto.getField("mail").set(valeur, "pas-un-mail");
            var violations = factory.getValidator().validate(valeur).stream()
                    .map(v -> v.getPropertyPath() + ":" + v.getConstraintDescriptor().getAnnotation().annotationType().getSimpleName()
                            + v.getConstraintDescriptor().getAttributes().getOrDefault("max", ""))
                    .sorted().toList();
            assertEquals(List.of("code:NotBlank", "id:Positive", "mail:Email", "nom:Size50"), violations);
        }
        String rapport = Files.readString(sources().resolve("exemple/Dto.java"));
        assertTrue(rapport.contains(RapportCopie.SOURCE_UNMATCHED + "\n    boolean coherent\n"));
        assertFalse(rapport.contains("calcul"));
    }

    @Test
    void refuseUneContrainteNonRepetableDeclareeAvecDesValeursDifferentes() throws Exception {
        source("Perso", """
                @Constraint(validatedBy = {}) @java.lang.annotation.Retention(java.lang.annotation.RetentionPolicy.RUNTIME)
                public @interface Perso { String message() default "x"; Class<?>[] groups() default {};
                    Class<? extends Payload>[] payload() default {}; int v(); }
                """);
        source("Entite", "class Entite { @Perso(v = 1) private String x; @Perso(v = 2) public String getX() { return x; } }");
        source("Dto", "@CopieContraintes(Entite.class) public class Dto { private String x; }");
        compile();
        assertTrue(assertThrows(IllegalArgumentException.class, this::process).getMessage().contains("non répétable"));
    }

    @Test
    void copieSurLeGetterRedefiniDUnAttributHeriteEtLeSignale() throws Exception {
        source("BaseDto", "public class BaseDto { protected Long id; protected boolean actif; public Long getId() { return id; } public boolean isActif() { return actif; } }");
        source("Entite", "class Entite { @Positive private Long id; @AssertTrue private boolean actif; }");
        source("Dto", """
                @CopieContraintes(Entite.class) public class Dto extends BaseDto {
                    @Override public Long getId() { return super.getId(); }               // C2 get
                    @Override public boolean isActif() { return super.isActif(); }        // C2 is
                }
                """);
        compile();
        byte[] parent = Files.readAllBytes(classes().resolve("exemple/BaseDto.class"));
        process();
        assertArrayEquals(parent, Files.readAllBytes(classes().resolve("exemple/BaseDto.class")));
        try (var loader = loader()) {
            Class<?> dto = loader.loadClass("exemple.Dto");
            VerificationCopieDemarrage.verifier(dto);
            assertNotNull(dto.getDeclaredMethod("getId").getAnnotation(Positive.class));
            assertNotNull(dto.getDeclaredMethod("isActif").getAnnotation(AssertTrue.class));
        }
        String rapport = Files.readString(sources().resolve("exemple/Dto.java"));
        assertTrue(rapport.contains(RapportCopie.SUR_GETTER + "\n    getId() : @Positive (Entite.id)\n    isActif() : @AssertTrue (Entite.actif)\n"));
        assertEquals(rapport, RapportCopie.refresh(rapport, rapport.substring(rapport.indexOf("Source : "), rapport.indexOf(RapportCopie.END))));
    }

    @Test
    void excludeSurLeGetterRedefiniNeCopieRien() throws Exception {
        source("BaseDto", "public class BaseDto { protected Long id; public Long getId() { return id; } }");
        source("Entite", "class Entite { @Positive private Long id; }");
        source("Dto", "@CopieContraintes(Entite.class) public class Dto extends BaseDto { @CopieContraintes.Exclude @Override public Long getId() { return super.getId(); } }");
        compile(); process();
        try (var loader = loader()) {
            assertNull(loader.loadClass("exemple.Dto").getDeclaredMethod("getId").getAnnotation(Positive.class));
        }
    }

    @Test
    void bloqueUnAttributHeriteSansGetterRedefiniEnExpliquantPourquoi() throws Exception {
        source("BaseDto", "public class BaseDto { protected Long id; protected boolean actif; }");
        source("Entite", "class Entite { @Positive private Long id; }");
        source("Dto", "@CopieContraintes(Entite.class) public class Dto extends BaseDto { }");
        compile();
        String message = assertThrows(IllegalArgumentException.class, this::process).getMessage();
        assertTrue(message.contains("/!\\ Cas particulier"));
        assertTrue(message.contains("Pourquoi"));
        assertTrue(message.contains("@Override public Long getId() { return super.getId(); }"));

        source("Entite", "class Entite { @AssertTrue private boolean actif; }");
        compile();
        assertTrue(assertThrows(IllegalArgumentException.class, this::process).getMessage()
                .contains("@Override public boolean isActif() { return super.isActif(); }"));

        // Solution 2 : la même contrainte déclarée dans le parent prime.
        source("BaseDto", "public class BaseDto { protected Long id; @AssertTrue protected boolean actif; }");
        compile();
        assertEquals(1, process());
    }

    @Test
    void uneRegleLocaleSurLeGetterDuDtoRemplaceLaFamilleCopiee() throws Exception {
        source("Entite", "class Entite { @NotBlank @Size(max = 150) private String titre; }");
        source("Dto", "@CopieContraintes(Entite.class) public class Dto { private String titre; @Size(max = 10) public String getTitre() { return titre; } }");
        compile(); process();
        try (var loader = loader()) {
            var champ = loader.loadClass("exemple.Dto").getDeclaredField("titre");
            assertNotNull(champ.getAnnotation(NotBlank.class));   // C4 : copiée sur l'attribut
            assertNull(champ.getAnnotation(Size.class));          // C4 : remplacée par la règle locale du getter
        }
    }

    @Test
    void refuseIncludeEtExcludeContradictoiresEntreAttributEtGetter() throws Exception {
        source("Entite", "class Entite { @NotBlank private String titre; }");
        source("Dto", "@CopieContraintes(Entite.class) public class Dto { @CopieContraintes.Exclude private String titre; @CopieContraintes.Include public String getTitre() { return titre; } }");
        compile();
        assertTrue(assertThrows(IllegalArgumentException.class, this::process).getMessage().contains("contradictoires"));
    }

    private static MethodNode methode(String nom, String descripteur, int acces) {
        return new MethodNode(Opcodes.ASM9, acces, nom, descripteur, null, null);
    }
}
