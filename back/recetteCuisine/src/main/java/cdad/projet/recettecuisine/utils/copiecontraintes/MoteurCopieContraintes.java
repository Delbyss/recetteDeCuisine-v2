package cdad.projet.recettecuisine.utils.copiecontraintes;

import cdad.projet.recettecuisine.utils.copiecontraintes.ProprieteBean.Membre;
import java.lang.reflect.Array;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.objectweb.asm.*;
import org.objectweb.asm.signature.*;
import org.objectweb.asm.tree.*;

/**
 * Moteur de la copie : transforme le bytecode d'un DTO annoté {@link CopieContraintes}.
 * Appelé par {@link LanceurCopieContraintes} au build, et par {@link VerificationCopieDemarrage}
 * (seulement {@link #empreinte}) au démarrage.
 *
 * <p>Travaille sur le bytecode avec ASM : aucune entité n'est chargée ni instanciée. Raisonne en
 * {@link ProprieteBean propriétés} comme Bean Validation : une propriété est déclarée par un attribut et/ou des
 * getters ({@link GetterBeanValidation}). Pour chaque propriété du DTO, {@link #copier} :
 * <ol>
 *   <li>retire les contraintes copiées au passage précédent (repérées par {@link MarqueurMembreCopie}) ;</li>
 *   <li>trouve la propriété source ({@link #selection}, {@link #source}) ;</li>
 *   <li>réunit ses contraintes (attribut + getters de toute la hiérarchie), filtrées et non redéfinies
 *       localement ({@link #contraintesACopier}) ;</li>
 *   <li>fait de même pour les contraintes des éléments ({@code List<@NotNull X>}, {@link #contraintesElements}) ;</li>
 *   <li>compare les types ({@link #correspondance}) : un DTO copié depuis le type source reçoit {@code @Valid}
 *       ({@link #validesAAjouter}) ;</li>
 *   <li>les clone sur l'attribut du DTO, ou à défaut sur son getter, puis pose {@link MarqueurMembreCopie}.</li>
 * </ol>
 * Pose enfin {@link TamponCopieDto} sur la classe. Toute incohérence lève {@link IllegalArgumentException}.
 *
 * <p>Vocabulaire : <b>descripteur</b> = nom ASM d'un type ({@code Ljakarta/validation/constraints/Size;}) ;
 * <b>famille</b> = contrainte logique ({@code Size.List} appartient à la famille {@code Size}) ;
 * <b>signature</b> = type générique complet ({@code Ljava/util/List<Ljava/lang/String;>;}).
 */
public final class MoteurCopieContraintes {
    /** À incrémenter quand le format de la copie change : les anciens DTO copiés sont alors refusés au démarrage. */
    static final int VERSION = 8;
    static final String CONFIGURATION = Type.getDescriptor(CopieContraintes.class);
    static final String EXCLUDE = Type.getDescriptor(CopieContraintes.Exclude.class);
    static final String INCLUDE = Type.getDescriptor(CopieContraintes.Include.class);
    static final String TAMPON_DTO = Type.getDescriptor(TamponCopieDto.class);
    static final String MARQUEUR_MEMBRE = Type.getDescriptor(MarqueurMembreCopie.class);
    static final String CONSTRAINT = "Ljakarta/validation/Constraint;";
    static final String VALID = "Ljakarta/validation/Valid;";
    /** Contraintes standard ({@code @Size}, {@code @NotNull}…) : valables aussi entre un type et son DTO copié. */
    private static final String STANDARD_CONSTRAINTS = "Ljakarta/validation/constraints/";
    /** Règles d'un conteneur, valables quel que soit le type de ses éléments ({@code List<RecetteTag>} vers {@code List<String>}). */
    private static final Set<String> CONTAINER_CONSTRAINTS = Set.of("Ljakarta/validation/constraints/NotNull;",
            "Ljakarta/validation/constraints/Null;", "Ljakarta/validation/constraints/Size;", "Ljakarta/validation/constraints/NotEmpty;");
    /** Chemin ASM fait seulement d'arguments génériques ({@code 0;}, {@code 1;0;}) : un élément au sens de Bean Validation. */
    private static final java.util.regex.Pattern ELEMENT = java.util.regex.Pattern.compile("(\\d+;)+");
    private static final String REPEATABLE = "Ljava/lang/annotation/Repeatable;";
    /** Seules contraintes transférables entre types différents (ex. relation {@code Recette} vers {@code Long}). */
    private static final Set<String> UNIVERSAL_CONSTRAINTS = Set.of(
            "Ljakarta/validation/constraints/NotNull;", "Ljakarta/validation/constraints/Null;");
    private final Function<String, byte[]> reader;
    /** Classes déjà lues pendant une copie, par nom interne ; vidé à chaque {@link #copier}. */
    private final Map<String, ClassNode> cache = new HashMap<>();
    /** Propriétés des classes nommées par {@code Include(source = …)} ; vidé à chaque {@link #copier}. */
    private final Map<String, Map<String, ProprieteBean>> proprietesIncluses = new HashMap<>();

    /** @param reader donne le bytecode d'une classe à partir de son nom interne ({@code cdad/.../Recette}) */
    public MoteurCopieContraintes(Function<String, byte[]> reader) { this.reader = Objects.requireNonNull(reader); }

    /**
     * Résultat d'une copie.
     *
     * @param bytecode        bytecode final du DTO
     * @param nonPrisEnCompte propriétés source sans correspondance dans le DTO (« type nom »), pour le rapport
     * @param nouveaux        propriétés DTO sans correspondance source, pour le rapport
     * @param surGetter       cas particulier : contraintes posées sur un getter du DTO (« getId() : @Positive (Recette.id) »)
     * @param sources         noms qualifiés des classes sources
     */
    public record Resultat(byte[] bytecode, List<String> nonPrisEnCompte, List<String> nouveaux,
                           List<String> surGetter, List<String> sources) {}

    /**
     * Copie les contraintes dans un DTO. Idempotent : un second passage sur le même bytecode donne le même résultat.
     *
     * @param original bytecode du DTO ; renvoyé tel quel s'il n'est pas annoté {@link CopieContraintes}
     * @throws IllegalArgumentException configuration invalide (source introuvable, types incompatibles…)
     */
    public Resultat copier(byte[] original) {
        cache.clear();
        proprietesIncluses.clear();
        ClassNode dto = read(original);
        AnnotationNode configuration = find(dto.visibleAnnotations, CONFIGURATION);
        if (configuration == null) return new Resultat(original, List.of(), List.of(), List.of(), List.of());
        if ((dto.access & Opcodes.ACC_RECORD) != 0) throw erreur("Le DTO doit être une classe mutable : " + dto.name);
        List<Type> sourceTypes = types(configuration, "value", List.of());
        // Sans classe source, seuls les Include qui nomment leur classe (source = …) copient quelque chose.
        boolean explicitOnly = sourceTypes.isEmpty() || Boolean.TRUE.equals(value(configuration, "onlyExplicitlyIncluded"));

        Map<String, byte[]> empreinte = new TreeMap<>();
        Map<String, ProprieteBean> sources = proprietesSources(sourceTypes, empreinte);
        for (String incluse : sourcesIncluses(dto)) collect(incluse, Map.of(), new LinkedHashMap<>(), empreinte);
        // Les propriétés héritées appartiennent déjà au contrat du DTO. Leur parent partagé
        // conserve ses propres annotations : ne jamais le modifier selon l'entité d'un enfant.
        Map<String, ProprieteBean> heritees = new LinkedHashMap<>();
        collect(dto.superName, parentVariables(dto, Map.of()), heritees, empreinte);
        Map<String, ProprieteBean> propres = proprietesPropres(dto);
        propres.values().forEach(p -> p.membres().forEach(MoteurCopieContraintes::clearCopied));

        Set<String> declared = new HashSet<>();
        List<String> added = new ArrayList<>();
        List<String> surGetter = new ArrayList<>();
        List<String> expected = new ArrayList<>();
        for (ProprieteBean heritee : heritees.values()) {
            if (propres.containsKey(heritee.nom)) continue; // getter redéfini dans le DTO : traité avec les propriétés propres
            Selection selection = selection(heritee, explicitOnly);
            ProprieteBean source = source(sources, selection, dto.name, heritee.nom);
            if (source != null && selection.principale()) declared.add(selection.sourceField());
            else if (source == null && heritee.attribut != null) added.add(display(heritee.signature) + " " + heritee.nom);
            if (source != null && selection.enabled()) verifierHerite(dto, heritee, source, selection);
            if (!selectionsElements(heritee).isEmpty()) {
                throw erreur("Include sur un élément de l'attribut hérité " + simple(heritee.proprietaire()) + "." + heritee.nom
                        + " : le parent partagé n'est jamais modifié. Redéclarer l'attribut dans " + simple(dto.name) + ".");
            }
        }
        for (ProprieteBean propre : propres.values()) {
            if (propre.attribut != null && heritees.containsKey(propre.nom)) {
                throw erreur("Attribut DTO masquant un attribut hérité : " + dto.name + "." + propre.nom);
            }
            Selection selection = selection(propre, explicitOnly);
            ProprieteBean source = source(sources, selection, dto.name, propre.nom);
            Map<String, Selection> inclus = selectionsElements(propre);
            if (source == null) {
                // Un getter seul (propriété calculée) sans correspondance n'est pas un attribut : rien à signaler.
                if (propre.attribut != null || heritees.containsKey(propre.nom)) added.add(display(propre.signature) + " " + propre.nom);
            } else if (selection.principale()) declared.add(selection.sourceField());
            if (selection.exclu() && !inclus.isEmpty()) {
                throw erreur("Exclude et Include sur un élément contradictoires pour " + dto.name + "." + propre.nom + " : n'en garder qu'un.");
            }
            List<AnnotationSource> selected = List.of();
            List<AnnotationSource> elements = new ArrayList<>();
            List<String> valides = new ArrayList<>();
            if (source != null && selection.enabled()) {
                Correspondance lien = correspondance(source.signature, propre.signature);
                selected = contraintesACopier(propre, source, selection);
                // Un élément qui porte son propre Include ne reçoit pas les contraintes d'élément de la propriété source.
                if (lien.compatible()) contraintesElements(propre, source, selection).stream().filter(a -> !inclus.containsKey(chemin(a))).forEach(elements::add);
                verifierType(dto.name, propre.nom, propre.signature, source, selection, lien, concat(selected, elements));
                valides.addAll(validesAAjouter(propre, lien, ""));
            }
            for (var inclusion : inclus.entrySet()) {
                String chemin = inclusion.getKey();
                String cibleElement = propre.nom + " (élément " + chemin + ")";
                ProprieteBean origine = source(sources, inclusion.getValue(), dto.name, cibleElement);
                String type = typeAuChemin(propre.signature, chemin, dto.name + "." + propre.nom);
                Correspondance lien = correspondance(origine.signature, type);
                List<AnnotationSource> copiees = contraintesIncluses(propre, chemin, origine, inclusion.getValue());
                verifierType(dto.name, cibleElement, type, origine, inclusion.getValue(), lien, copiees);
                elements.addAll(copiees);
                validesAAjouter(propre, lien, chemin).stream().filter(c -> !valides.contains(c)).forEach(valides::add);
            }
            Membre cible = propre.attribut != null ? propre.attribut : propre.getters.getLast();
            poser(cible, selected, elements, valides, expected);
            if (cible.estGetter() && (!selected.isEmpty() || !elements.isEmpty() || !valides.isEmpty())) {
                String origine = source != null ? simple(source.proprietaire()) + "." + source.nom : "éléments";
                surGetter.add(cible.libelle() + " : " + noms(selected, elements, valides) + " (" + origine + ")");
            }
        }
        List<String> omitted = sources.values().stream().filter(p -> !declared.contains(p.nom))
                .map(p -> display(p.signature) + " " + p.nom).toList();
        if (dto.visibleAnnotations == null) dto.visibleAnnotations = new ArrayList<>();
        dto.visibleAnnotations.removeIf(a -> a.desc.equals(TAMPON_DTO));
        AnnotationNode applied = new AnnotationNode(TAMPON_DTO);
        applied.values = new ArrayList<>(List.of("version", VERSION, "empreinte", digest(empreinte), "annotations", expected));
        dto.visibleAnnotations.add(applied);
        ClassWriter writer = new ClassWriter(0);
        dto.accept(writer);
        return new Resultat(writer.toByteArray(), omitted, added.stream().distinct().toList(), surGetter,
                sourceTypes.stream().map(Type::getClassName).toList());
    }

    /**
     * Recalcule au démarrage l'empreinte enregistrée dans {@link TamponCopieDto#empreinte()} :
     * bytecode des sources et des parents du DTO. Une différence signale une source recompilée sans copie.
     */
    String empreinte(Class<?> dto, Class<?>[] sources) {
        Map<String, byte[]> bytes = new TreeMap<>();
        for (Class<?> source : sources) collect(Type.getInternalName(source), Map.of(), new LinkedHashMap<>(), bytes);
        ClassNode target = node(Type.getInternalName(dto));
        for (String incluse : sourcesIncluses(target)) collect(incluse, Map.of(), new LinkedHashMap<>(), bytes);
        collect(target.superName, parentVariables(target, Map.of()), new LinkedHashMap<>(), bytes);
        return digest(bytes);
    }

    /** Classes nommées par {@code Include(source = …)} dans le DTO et ses parents, sur un membre ou un élément. */
    private Set<String> sourcesIncluses(ClassNode dto) {
        Set<String> result = new TreeSet<>();
        for (ClassNode type = dto; type != null; type = type.superName == null || type.superName.startsWith("java/") ? null : node(type.superName)) {
            List<AnnotationNode> includes = new ArrayList<>();
            for (FieldNode field : type.fields) { includes.addAll(safe(field.visibleAnnotations)); includes.addAll(safe(field.visibleTypeAnnotations)); }
            for (MethodNode method : type.methods) { includes.addAll(safe(method.visibleAnnotations)); includes.addAll(safe(method.visibleTypeAnnotations)); }
            includes.stream().filter(a -> a.desc.equals(INCLUDE)).map(a -> classeSource(a)).filter(Objects::nonNull).forEach(result::add);
        }
        return result;
    }

    /** Classe de {@code Include(source = …)}, nom interne, ou {@code null} si absente ({@code void.class}). */
    private static String classeSource(AnnotationNode include) {
        return value(include, "source") instanceof Type type && type.getSort() == Type.OBJECT ? type.getInternalName() : null;
    }

    /** Propriétés d'une classe nommée par {@code Include(source = …)}, mises en cache le temps d'une copie. */
    private Map<String, ProprieteBean> proprietesDe(String classe) {
        return proprietesIncluses.computeIfAbsent(classe, c -> proprietesSources(List.of(Type.getObjectType(c)), new TreeMap<>()));
    }

    /**
     * Propriétés de toutes les sources. Un même nom dans deux sources est refusé. Un getter seul sans contrainte
     * (méthode calculée de l'entité) est ignoré : il n'y a rien à copier et ce n'est pas un attribut à signaler.
     */
    private Map<String, ProprieteBean> proprietesSources(List<Type> sourceTypes, Map<String, byte[]> empreinte) {
        Map<String, ProprieteBean> result = new LinkedHashMap<>();
        for (Type type : sourceTypes) {
            Map<String, ProprieteBean> proprietes = new LinkedHashMap<>();
            collect(type.getInternalName(), Map.of(), proprietes, empreinte);
            for (ProprieteBean propriete : proprietes.values()) {
                if (propriete.attribut == null && propriete.getters.stream().noneMatch(this::porteContrainte)) continue;
                if (result.putIfAbsent(propriete.nom, propriete) != null) throw erreur("Attribut source en doublon : " + propriete.nom);
            }
        }
        return result;
    }

    /** Propriétés déclarées par le DTO lui-même : ses attributs d'instance et ses getters. */
    private Map<String, ProprieteBean> proprietesPropres(ClassNode dto) {
        Map<String, ProprieteBean> result = new LinkedHashMap<>();
        for (FieldNode field : dto.fields) {
            if (!instance(field)) {
                if (configure(field.visibleAnnotations)) throw erreur("Include/Exclude interdit sur un champ statique ou synthétique : " + dto.name + "." + field.name);
                continue;
            }
            ProprieteBean propriete = result.computeIfAbsent(field.name, ProprieteBean::new);
            propriete.attribut = Membre.de(field, dto.name);
            propriete.signature = signature(field);
        }
        for (MethodNode method : dto.methods) {
            String nom = GetterBeanValidation.nomPropriete(method);
            if (nom == null) {
                if (configure(method.visibleAnnotations)) throw erreur("Include/Exclude exige un attribut d'instance ou un getter (get/is/has) : " + dto.name + "." + method.name);
                continue;
            }
            ProprieteBean propriete = result.computeIfAbsent(nom, ProprieteBean::new);
            propriete.getters.add(Membre.de(method, dto.name));
            if (propriete.signature == null) propriete.signature = GetterBeanValidation.signatureRetour(method);
        }
        return result;
    }

    /**
     * Ajoute à {@code proprietes} les propriétés de {@code name} et de ses parents (attributs d'instance et getters),
     * types génériques résolus (ex. {@code Base<Long>.id} devient {@code Long}), et à {@code bytes} leur bytecode
     * pour l'empreinte. Les parents sont lus d'abord : les getters sont rangés du plus haut au plus bas.
     *
     * @param variables valeurs des paramètres génériques de {@code name} (ex. {@code T -> Ljava/lang/Long;})
     */
    private void collect(String name, Map<String, String> variables, Map<String, ProprieteBean> proprietes, Map<String, byte[]> bytes) {
        collect(name, variables, proprietes, bytes, new HashSet<>());
    }

    /** @param interfacesVues interfaces déjà lues : une interface implémentée par l'enfant et le parent ne compte qu'une fois */
    private void collect(String name, Map<String, String> variables, Map<String, ProprieteBean> proprietes, Map<String, byte[]> bytes, Set<String> interfacesVues) {
        if (name == null || name.equals("java/lang/Object") || name.equals("java/lang/Record")) return;
        bytes.put(name, reader.apply(name));
        ClassNode type = node(name);
        if (type.superName != null) collect(type.superName, parentVariables(type, variables), proprietes, bytes, interfacesVues);
        // Bean Validation applique aussi les règles des getters d'interface. Les interfaces du JDK n'en portent pas.
        List<String> interfaces = shape(type).interfaces();
        for (int i = 0; i < type.interfaces.size(); i++) {
            String nom = type.interfaces.get(i);
            if (nom.startsWith("java/") || !interfacesVues.add(nom)) continue;
            String signature = i < interfaces.size() ? resolve(interfaces.get(i), variables) : null;
            collectInterface(nom, signature == null ? Map.of() : variablesDe(node(nom), signature), proprietes, bytes, interfacesVues);
        }
        for (FieldNode field : type.fields) {
            if (!instance(field)) continue;
            ProprieteBean propriete = proprietes.computeIfAbsent(field.name, ProprieteBean::new);
            if (propriete.attribut != null) throw erreur("Attribut source en doublon : " + field.name);
            propriete.attribut = Membre.de(field, name);
            propriete.signature = resolve(signature(field), variables); // l'attribut prime sur le type d'un getter
        }
        for (MethodNode method : type.methods) {
            String nom = GetterBeanValidation.nomPropriete(method);
            if (nom == null) continue;
            ProprieteBean propriete = proprietes.computeIfAbsent(nom, ProprieteBean::new);
            propriete.getters.add(Membre.de(method, name));
            if (propriete.signature == null) propriete.signature = resolve(GetterBeanValidation.signatureRetour(method), variables);
        }
    }

    /**
     * Getters d'une interface et de ses interfaces parentes. Seuls ceux qui portent une contrainte comptent :
     * un getter abstrait sans règle ne déclare pas de propriété.
     */
    private void collectInterface(String name, Map<String, String> variables, Map<String, ProprieteBean> proprietes, Map<String, byte[]> bytes, Set<String> interfacesVues) {
        bytes.put(name, reader.apply(name));
        ClassNode type = node(name);
        List<String> interfaces = shape(type).interfaces();
        for (int i = 0; i < type.interfaces.size(); i++) {
            String nom = type.interfaces.get(i);
            if (nom.startsWith("java/") || !interfacesVues.add(nom)) continue;
            String signature = i < interfaces.size() ? resolve(interfaces.get(i), variables) : null;
            collectInterface(nom, signature == null ? Map.of() : variablesDe(node(nom), signature), proprietes, bytes, interfacesVues);
        }
        for (MethodNode method : type.methods) {
            String nom = GetterBeanValidation.nomPropriete(method);
            if (nom == null || !porteContrainte(Membre.de(method, name))) continue;
            ProprieteBean propriete = proprietes.computeIfAbsent(nom, ProprieteBean::new);
            propriete.getters.add(Membre.de(method, name));
            if (propriete.signature == null) propriete.signature = resolve(GetterBeanValidation.signatureRetour(method), variables);
        }
    }

    /** Valeurs des paramètres génériques du parent de {@code type}, vues depuis {@code type}. */
    private Map<String, String> parentVariables(ClassNode type, Map<String, String> variables) {
        Shape shape = shape(type);
        if (shape.parent() == null || type.superName == null) return new LinkedHashMap<>();
        return variablesDe(node(type.superName), resolve(shape.parent(), variables));
    }

    /** Paramètres génériques de {@code type} associés aux arguments de {@code signature} ({@code Base<Ljava/lang/Long;>}). */
    private static Map<String, String> variablesDe(ClassNode type, String signature) {
        var result = new LinkedHashMap<String, String>();
        List<String> args = arguments(signature);
        List<String> names = shape(type).parameters();
        for (int i = 0; i < Math.min(names.size(), args.size()); i++) result.put(names.get(i), args.get(i));
        return result;
    }

    /** {@code true} si l'annotation (ou sa famille) est une contrainte Jakarta, c.-à-d. porte {@code @Constraint}. */
    private boolean contrainte(AnnotationNode annotation) {
        String family = family(annotation);
        return all(node(Type.getType(family).getInternalName())).stream().anyMatch(a -> CONSTRAINT.equals(a.node().desc));
    }

    /** {@code true} si le membre porte une contrainte, sur lui-même ou entre les chevrons ({@code List<@NotNull X>}). */
    private boolean porteContrainte(Membre membre) {
        return concat(all(membre), elements(membre)).stream().anyMatch(a -> contrainte(a.node()));
    }

    /**
     * Configuration de copie d'une propriété DTO, ou d'un de ses éléments, lue depuis {@link CopieContraintes.Include}/{@link CopieContraintes.Exclude}.
     *
     * @param sourceField nom de la propriété source
     * @param sourceClass classe de {@code Include(source = …)} (nom interne), ou {@code null} : classes de {@code @CopieContraintes}
     * @param explicit    {@code Include} présent : une source introuvable devient une erreur
     * @param enabled     la copie a lieu (ni {@code Exclude}, ni mode explicite sans {@code Include})
     * @param exclu       {@code Exclude} présent
     * @param only        familles autorisées (descripteurs) ; vide = toutes
     * @param except      familles refusées (descripteurs)
     */
    private record Selection(String sourceField, String sourceClass, boolean explicit, boolean enabled, boolean exclu,
                             Set<String> only, Set<String> except) {
        boolean accepts(String descriptor, String family) {
            return (only.isEmpty() || only.contains(descriptor) || only.contains(family))
                    && !except.contains(descriptor) && !except.contains(family);
        }

        /** La source est une classe de {@code @CopieContraintes} : compte pour le rapport des attributs non pris en compte. */
        boolean principale() { return sourceClass == null; }
    }

    /**
     * Lit et valide la configuration d'une propriété, posée sur son attribut ou sur son getter (pas de contradiction
     * entre les deux) ; {@code explicitOnly} vient de {@link CopieContraintes#onlyExplicitlyIncluded()}.
     */
    private Selection selection(ProprieteBean propriete, boolean explicitOnly) {
        List<AnnotationNode> includes = new ArrayList<>();
        boolean excluded = false;
        for (Membre membre : propriete.membres()) {
            AnnotationNode include = find(membre.visibles(), INCLUDE);
            if (include != null) includes.add(include);
            excluded |= find(membre.visibles(), EXCLUDE) != null;
        }
        if (!includes.isEmpty() && excluded) {
            throw erreur("Include et Exclude contradictoires pour " + propriete.nom + " (attribut ou getter) : n'en garder qu'un.");
        }
        if (includes.stream().map(MoteurCopieContraintes::cle).distinct().count() > 1) {
            throw erreur("Include différents sur l'attribut et le getter de " + propriete.nom + " : n'en garder qu'un.");
        }
        if (includes.isEmpty()) return new Selection(propriete.nom, null, false, !excluded && !explicitOnly, excluded, Set.of(), Set.of());
        return lireInclude(includes.getFirst(), propriete.nom);
    }

    /**
     * Include d'un élément ({@code List<@CopieContraintes.Include(…) String>}), par chemin ASM ({@code 0;}).
     * {@code sourceField} y est obligatoire : un élément n'a pas de nom à rapprocher de la source.
     */
    private Map<String, Selection> selectionsElements(ProprieteBean propriete) {
        Map<String, AnnotationNode> parChemin = new TreeMap<>();
        for (Membre membre : propriete.membres()) {
            for (AnnotationSource include : elements(membre)) {
                if (!include.node().desc.equals(INCLUDE)) continue;
                AnnotationNode deja = parChemin.putIfAbsent(chemin(include), include.node());
                if (deja != null && !cle(deja).equals(cle(include.node()))) {
                    throw erreur("Include différents sur l'élément " + chemin(include) + " de " + propriete.nom + " (attribut et getter) : n'en garder qu'un.");
                }
            }
        }
        Map<String, Selection> result = new LinkedHashMap<>();
        parChemin.forEach((chemin, include) -> {
            if (!(value(include, "sourceField") instanceof String champ) || champ.isEmpty()) {
                throw erreur("Include sur un élément de " + propriete.nom + " : sourceField obligatoire.");
            }
            result.put(chemin, lireInclude(include, propriete.nom));
        });
        return result;
    }

    /** Selection d'un {@code Include} explicite, sur une propriété ou sur un élément. */
    private Selection lireInclude(AnnotationNode include, String nom) {
        Set<String> only = descriptors(include, "only", nom);
        Set<String> except = descriptors(include, "except", nom);
        if (!only.isEmpty() && !except.isEmpty()) throw erreur("only et except incompatibles pour " + nom);
        String source = value(include, "sourceField") instanceof String champ ? champ : "";
        if (!source.isEmpty() && (source.isBlank() || !source.equals(source.strip()))) {
            throw erreur("sourceField invalide pour " + nom + " : '" + source + "'");
        }
        return new Selection(source.isEmpty() ? nom : source, classeSource(include), true, true, false, only, except);
    }

    /** Descripteurs des familles listées dans {@code only} ou {@code except} ; refuse ce qui n'est pas une contrainte. */
    private Set<String> descriptors(AnnotationNode annotation, String key, String target) {
        if (annotation == null) return Set.of();
        Set<String> result = new HashSet<>();
        for (Type type : types(annotation, key, List.of())) {
            ClassNode candidate = node(type.getInternalName());
            String descriptor = type.getDescriptor();
            if (contrainte(new AnnotationNode(descriptor))) {
                result.add(descriptor);
                continue;
            }
            // Accepte aussi Size.List.class, normalisé vers la famille Size.class.
            MethodNode value = candidate.methods.stream().filter(m -> m.name.equals("value") && m.desc.startsWith("()[L"))
                    .findFirst().orElse(null);
            if (value != null) {
                Type element = Type.getReturnType(value.desc).getElementType();
                AnnotationNode repeatable = find(node(element.getInternalName()).visibleAnnotations, REPEATABLE);
                if (repeatable != null && type.equals(value(repeatable, "value"))
                        && contrainte(new AnnotationNode(element.getDescriptor()))) {
                    result.add(element.getDescriptor());
                    continue;
                }
            }
            throw erreur("Le filtre " + key + " de " + target + " doit désigner une contrainte Jakarta Validation : " + type.getClassName());
        }
        return Set.copyOf(result);
    }

    /**
     * Propriété source de la propriété DTO, ou {@code null} : dans la classe de {@code Include(source = …)}, sinon dans
     * les classes de {@code @CopieContraintes}. Erreur si l'{@code Include} explicite ne trouve rien.
     */
    private ProprieteBean source(Map<String, ProprieteBean> sources, Selection selection, String dto, String target) {
        if (selection.explicit() && selection.principale() && sources.isEmpty()) {
            throw erreur("Include sans classe pour " + dto + "." + target + " : @CopieContraintes ne déclare aucune classe, préciser Include(source = …).");
        }
        ProprieteBean source = (selection.principale() ? sources : proprietesDe(selection.sourceClass())).get(selection.sourceField());
        if (source == null && selection.explicit()) {
            String classe = selection.principale() ? "" : simple(selection.sourceClass()) + ".";
            throw erreur("Champ source introuvable : " + classe + selection.sourceField() + " pour " + dto + "." + target);
        }
        return source;
    }

    /**
     * Contraintes de la source à copier : celles de tous ses membres (attribut + getters, cumulés comme en
     * Bean Validation), filtrées par la sélection. Une famille déjà écrite dans le DTO, sur l'attribut ou sur le
     * getter, n'est pas copiée : la règle locale remplace celle de la source.
     */
    private List<AnnotationSource> contraintesACopier(ProprieteBean cible, ProprieteBean source, Selection selection) {
        Set<String> local = new HashSet<>();
        cible.membres().forEach(m -> all(m).forEach(a -> local.add(family(a.node()))));
        List<AnnotationSource> candidates = source.membres().stream().flatMap(m -> all(m).stream()).filter(a -> {
            String family = family(a.node());
            return selection.accepts(a.node().desc, family) && !local.contains(family) && contrainte(a.node());
        }).toList();
        return fusionner(candidates, source);
    }

    /**
     * Regroupe les contraintes cumulées par famille, avec le même effet qu'en Bean Validation, qui les applique toutes :
     * une contrainte identique déclarée deux fois (attribut et getter) n'est copiée qu'une fois ; des valeurs différentes
     * ({@code @Size(max = 50)} et {@code @Size(max = 100)}) sont réunies dans le conteneur répétable ({@code @Size.List}).
     * Une contrainte non répétable déclarée avec des valeurs différentes ne peut pas être reproduite : erreur.
     */
    private List<AnnotationSource> fusionner(List<AnnotationSource> candidates, ProprieteBean source) {
        Map<String, Map<String, AnnotationSource>> parFamille = new LinkedHashMap<>();
        for (AnnotationSource candidate : candidates) {
            String family = family(candidate.node());
            List<?> elements = family.equals(candidate.node().desc) ? List.of(candidate.node()) : (List<?>) value(candidate.node(), "value");
            for (Object element : elements) {
                AnnotationNode node = (AnnotationNode) element;
                parFamille.computeIfAbsent(family, f -> new LinkedHashMap<>()).putIfAbsent(cle(node), new AnnotationSource(node, candidate.visible()));
            }
        }
        List<AnnotationSource> result = new ArrayList<>();
        parFamille.forEach((family, distinctes) -> {
            if (distinctes.size() == 1) { result.add(distinctes.values().iterator().next()); return; }
            AnnotationNode repeatable = find(node(Type.getType(family).getInternalName()).visibleAnnotations, REPEATABLE);
            if (repeatable == null) {
                throw erreur("Contrainte @" + simple(Type.getType(family).getInternalName()) + " déclarée avec des valeurs différentes"
                        + " sur " + simple(source.proprietaire()) + "." + source.nom + " (attribut et/ou getters) et non répétable :"
                        + " impossible de la copier telle que Bean Validation l'applique. Unifier ces déclarations.");
            }
            AnnotationNode conteneur = new AnnotationNode(((Type) value(repeatable, "value")).getDescriptor());
            conteneur.values = new ArrayList<>(List.of("value", distinctes.values().stream().map(AnnotationSource::node).toList()));
            result.add(new AnnotationSource(conteneur, distinctes.values().stream().anyMatch(AnnotationSource::visible)));
        });
        return result;
    }

    /**
     * Contraintes des éléments de la source ({@code List<@NotNull Ustensile>}), pour le même élément du DTO : même
     * filtre que la propriété, et une famille écrite sur cet élément dans le DTO remplace celle de la source.
     */
    private List<AnnotationSource> contraintesElements(ProprieteBean cible, ProprieteBean source, Selection selection) {
        Set<String> local = new HashSet<>();
        cible.membres().forEach(m -> elements(m).forEach(a -> local.add(chemin(a) + "|" + family(a.node()))));
        Map<String, AnnotationSource> result = new LinkedHashMap<>();
        Set<String> familles = new HashSet<>();
        for (AnnotationSource candidate : source.membres().stream().flatMap(m -> elements(m).stream()).toList()) {
            String family = family(candidate.node());
            String element = chemin(candidate) + "|" + family;
            if (!selection.accepts(candidate.node().desc, family) || local.contains(element) || !contrainte(candidate.node())) continue;
            // Attribut et getter Lombok portent le même élément : une contrainte identique n'est copiée qu'une fois.
            if (result.putIfAbsent(chemin(candidate) + "|" + cle(candidate.node()), candidate) == null && !familles.add(element)) {
                throw erreur("Contrainte d'élément @" + simple(Type.getType(family).getInternalName()) + " déclarée avec des valeurs"
                        + " différentes sur " + simple(source.proprietaire()) + "." + source.nom + " (attribut et getters). Unifier ces déclarations.");
            }
        }
        return List.copyOf(result.values());
    }

    /**
     * Lien entre le type source et le type DTO d'une propriété.
     *
     * @param niveau degré de ressemblance des deux types
     * @param dtos   chemins ASM des DTO copiés à la place du type source : {@code ""} = la propriété, {@code 0;} = {@code List<ici>}
     */
    private record Correspondance(Niveau niveau, List<String> dtos) {
        static final Correspondance CONTENEUR = new Correspondance(Niveau.CONTENEUR, List.of());
        static final Correspondance DIFFERENT = new Correspondance(Niveau.DIFFERENT, List.of());

        boolean compatible() { return niveau == Niveau.COMPATIBLE; }
        boolean identique() { return compatible() && dtos.isEmpty(); }
    }

    private enum Niveau {
        /** Même forme : types identiques, ou DTO copiés à la place du type source. */
        COMPATIBLE,
        /** Même conteneur, éléments différents ({@code List<RecetteTag>} vers {@code List<String>}) : seules les règles du conteneur valent. */
        CONTENEUR,
        DIFFERENT
    }

    /**
     * Compare deux signatures morceau par morceau : un type DTO correspond au type source s'il est identique, ou si le DTO
     * est annoté {@code @CopieContraintes(source)} ({@code List<Ustensile>} vers {@code List<UstensileDto>}). Rien n'est
     * deviné : sans cette annotation, les types sont différents.
     */
    private Correspondance correspondance(String source, String cible) {
        var dtos = new ArrayList<String>();
        if (comparer(source, cible, "", dtos)) return new Correspondance(Niveau.COMPATIBLE, List.copyOf(dtos));
        boolean conteneur = source.charAt(0) == 'L' && cible.charAt(0) == 'L' && brut(source).equals(brut(cible))
                && !arguments(source).isEmpty() && arguments(source).size() == arguments(cible).size();
        return conteneur ? Correspondance.CONTENEUR : Correspondance.DIFFERENT;
    }

    /** @param chemin chemin ASM du type comparé ({@code [} tableau, {@code *} borne de joker, {@code 0;} argument générique) */
    private boolean comparer(String source, String cible, String chemin, List<String> dtos) {
        if (source.equals(cible)) return true;
        char c = source.charAt(0);
        if (c != cible.charAt(0)) return false;
        if (c == '[') return comparer(source.substring(1), cible.substring(1), chemin + "[", dtos);
        if (c == '+' || c == '-') return comparer(source.substring(1), cible.substring(1), chemin + "*", dtos);
        if (c != 'L') return false;
        List<String> argumentsSource = arguments(source), argumentsCible = arguments(cible);
        if (!brut(source).equals(brut(cible))) {
            boolean dto = argumentsSource.isEmpty() && argumentsCible.isEmpty() && copieDepuis(brut(cible), brut(source));
            if (dto) dtos.add(chemin);
            return dto;
        }
        if (argumentsSource.size() != argumentsCible.size()) return false;
        for (int i = 0; i < argumentsSource.size(); i++) {
            if (!comparer(argumentsSource.get(i), argumentsCible.get(i), chemin + i + ";", dtos)) return false;
        }
        return true;
    }

    /**
     * Chemins où ajouter {@code @Valid} : chaque DTO copié depuis le type source, pour que son intérieur soit validé.
     * Posé sur l'élément d'un générique ({@code List<@Valid X>}), la forme recommandée par Hibernate Validator, sinon
     * (propriété, tableau) sur la propriété. Rien n'est ajouté là où le DTO écrit déjà {@code @Valid}. Un {@code @Valid}
     * écrit sur la propriété ne couvre que l'objet lui-même ou le premier niveau d'éléments (valeurs d'une {@code Map}) :
     * dans {@code @Valid List<List<X>>}, le copieur ajoute encore {@code List<List<@Valid X>>}.
     *
     * @param prefixe chemin de l'élément comparé ({@code ""} pour la propriété)
     */
    private static List<String> validesAAjouter(ProprieteBean propre, Correspondance lien, String prefixe) {
        boolean surPropriete = propre.membres().stream().anyMatch(m -> find(m.visibles(), VALID) != null);
        String premierNiveau = propre.signature.startsWith("Ljava/util/Map<") ? "1;" : "0;";
        return lien.dtos().stream().map(chemin -> prefixe + chemin).map(chemin -> ELEMENT.matcher(chemin).matches() ? chemin : "")
                .filter(chemin -> !(surPropriete && (chemin.isEmpty() || chemin.equals(premierNiveau))))
                .filter(chemin -> propre.membres().stream().flatMap(m -> elements(m).stream())
                        .noneMatch(a -> chemin(a).equals(chemin) && a.node().desc.equals(VALID)))
                .distinct().toList();
    }

    /** Type de l'élément au chemin {@code 0;1;…} : {@code Map<String, List<Long>>} au chemin {@code 1;0;} donne {@code Long}. */
    private static String typeAuChemin(String signature, String chemin, String cible) {
        String type = signature;
        for (String etape : chemin.split(";")) {
            List<String> arguments = arguments(type);
            int index = Integer.parseInt(etape);
            if (index >= arguments.size()) throw erreur("Élément " + chemin + " introuvable dans le type de " + cible);
            type = arguments.get(index);
        }
        return type;
    }

    /**
     * Contraintes de la propriété {@code origine} pour l'élément {@code chemin} ({@code List<@Include(…) String>}) :
     * filtrées par l'{@code Include}, une famille écrite sur cet élément dans le DTO remplace celle de la source.
     */
    private List<AnnotationSource> contraintesIncluses(ProprieteBean cible, String chemin, ProprieteBean origine, Selection selection) {
        Set<String> local = new HashSet<>();
        cible.membres().forEach(m -> elements(m).stream().filter(a -> chemin(a).equals(chemin)).forEach(a -> local.add(family(a.node()))));
        List<AnnotationSource> candidates = origine.membres().stream().flatMap(m -> all(m).stream()).filter(a -> {
            String family = family(a.node());
            return selection.accepts(a.node().desc, family) && !local.contains(family) && contrainte(a.node());
        }).toList();
        TypePath path = TypePath.fromString(chemin);
        return fusionner(candidates, origine).stream().map(a -> {
            var element = new TypeAnnotationNode(0, path, a.node().desc);
            a.node().accept(element);
            return new AnnotationSource(element, a.visible());
        }).toList();
    }

    /** {@code true} si la classe {@code dto} est annotée {@code @CopieContraintes} avec {@code source} parmi ses sources. */
    private boolean copieDepuis(String dto, String source) {
        if (dto.startsWith("java/")) return false;
        AnnotationNode configuration = find(node(dto).visibleAnnotations, CONFIGURATION);
        return configuration != null && types(configuration, "value", List.of()).stream().anyMatch(t -> t.getInternalName().equals(source));
    }

    /**
     * Types identiques : toutes les contraintes passent. DTO copié depuis le type source : seules les contraintes
     * standard passent ({@code @Size} d'une liste vaut pour toute liste). Autre changement de type : {@code Include}
     * explicite et contraintes universelles de nullabilité seulement ; aucune compatibilité de validateur personnalisé
     * n'est devinée.
     */
    private void verifierType(String dto, String target, String signature, ProprieteBean source,
            Selection selection, Correspondance lien, List<AnnotationSource> selected) {
        if (lien.identique()) return;
        if (lien.compatible()) {
            List<AnnotationSource> autres = selected.stream().filter(a -> !family(a.node()).startsWith(STANDARD_CONSTRAINTS)).toList();
            if (autres.isEmpty()) return;
            throw erreur("Contrainte non standard " + noms(autres, List.of(), List.of()) + " sur " + simple(source.proprietaire()) + "."
                    + source.nom + " : elle ne s'applique pas à " + display(signature) + " (" + dto + "." + target + ")."
                    + " L'écrire dans le DTO, ou utiliser Include(except = …).");
        }
        if (lien.niveau() == Niveau.CONTENEUR) {
            List<AnnotationSource> autres = selected.stream().filter(a -> !CONTAINER_CONSTRAINTS.contains(family(a.node()))).toList();
            if (autres.isEmpty()) return;
            throw erreur("Contrainte " + noms(autres, List.of(), List.of()) + " sur " + simple(source.proprietaire()) + "." + source.nom
                    + " : les éléments de " + display(source.signature) + " et " + display(signature) + " (" + dto + "." + target + ")"
                    + " sont différents, seules @NotNull, @Null, @Size et @NotEmpty passent d'un conteneur à l'autre."
                    + " L'écrire dans le DTO, ou utiliser Include(except = …).");
        }
        if (!selection.explicit() || selected.stream().anyMatch(a -> !UNIVERSAL_CONSTRAINTS.contains(family(a.node())))) {
            throw erreur("Type différent pour " + dto + "." + target + " : " + display(source.signature)
                    + " -> " + display(signature) + ". Utiliser Exclude, ou Include avec une sélection de contraintes"
                    + " universelles (NotNull/Null) ; les autres contraintes doivent rester locales.");
        }
    }

    /**
     * Cas particulier : la propriété est héritée d'un parent DTO partagé et la source lui donne des règles.
     * Le parent n'est jamais modifié et la règle n'est jamais ignorée : le build échoue avec les solutions.
     */
    private void verifierHerite(ClassNode dto, ProprieteBean heritee, ProprieteBean source, Selection selection) {
        Correspondance lien = correspondance(source.signature, heritee.signature);
        List<AnnotationSource> selected = contraintesACopier(heritee, source, selection);
        List<AnnotationSource> elements = lien.compatible() ? contraintesElements(heritee, source, selection) : List.of();
        verifierType(dto.name, heritee.nom, heritee.signature, source, selection, lien, concat(selected, elements));
        List<String> valides = validesAAjouter(heritee, lien, "");
        if (selected.isEmpty() && elements.isEmpty() && valides.isEmpty()) return;
        String parent = simple(heritee.proprietaire());
        String type = display(heritee.signature);
        String getter = GetterBeanValidation.nomGetterConseille(heritee.nom, heritee.signature);
        throw erreur("""
                /!\\ Cas particulier, attribut hérité : %1$s.%2$s porte %3$s, mais %2$s est déclaré dans %4$s, parent partagé par d'autres DTO.
                Pourquoi : le copieur ne modifie jamais un parent partagé (tous ses enfants recevraient les règles de %1$s),
                et ignorer la règle la ferait disparaître sans prévenir.
                Solutions :
                  1. Redéfinir le getter dans %5$s pour y recevoir la règle (ou y ajouter @CopieContraintes.Exclude pour ne rien copier) :
                         @Override public %6$s %7$s() { return super.%7$s(); }
                  2. Déclarer la même contrainte dans %4$s.%2$s : une règle locale prime sur la règle copiée.
                """.formatted(simple(source.proprietaire()), heritee.nom, noms(selected, elements, valides), parent, simple(dto.name), type, getter));
    }

    /** Paramètres génériques d'une classe ({@code T}…), signature de son parent ({@code Base<TT;>}) et de ses interfaces. */
    private record Shape(List<String> parameters, String parent, List<String> interfaces) {}
    private static Shape shape(ClassNode type) {
        if (type.signature == null) return new Shape(List.of(), null, List.of());
        var names = new ArrayList<String>();
        var parent = new SignatureWriter();
        var interfaces = new ArrayList<SignatureWriter>();
        new SignatureReader(type.signature).accept(new SignatureVisitor(Opcodes.ASM9) {
            @Override public void visitFormalTypeParameter(String name) { names.add(name); }
            @Override public SignatureVisitor visitSuperclass() { return parent; }
            @Override public SignatureVisitor visitInterface() { var writer = new SignatureWriter(); interfaces.add(writer); return writer; }
        });
        return new Shape(names, parent.toString(), interfaces.stream().map(SignatureWriter::toString).toList());
    }

    /** Remplace dans {@code signature} les variables de type par leur valeur ({@code TT;} devient {@code Ljava/lang/Long;}). */
    private static String resolve(String signature, Map<String, String> variables) {
        var writer = new SignatureWriter() {
            @Override public void visitTypeVariable(String name) {
                String replacement = variables.get(name);
                if (replacement == null || replacement.equals("T" + name + ";")) super.visitTypeVariable(name);
                else new SignatureReader(replacement).acceptType(this);
            }
        };
        new SignatureReader(signature).acceptType(writer);
        return writer.toString();
    }

    /** Arguments génériques de premier niveau : {@code Map<K, List<V>>} donne {@code [K, List<V>]}. */
    private static List<String> arguments(String signature) {
        int start = signature.indexOf('<');
        if (start < 0) return List.of();
        var result = new ArrayList<String>();
        int pos = start + 1;
        while (signature.charAt(pos) != '>') {
            int end = typeEnd(signature, pos);
            result.add(signature.substring(pos, end));
            pos = end;
        }
        return result;
    }

    /** Position juste après le type qui commence à {@code pos} dans une signature. */
    private static int typeEnd(String text, int pos) {
        char c = text.charAt(pos);
        if (c == '[' || c == '+' || c == '-') return typeEnd(text, pos + 1);
        if (c != 'L' && c != 'T') return pos + 1;
        int depth = 0;
        while (pos < text.length()) {
            c = text.charAt(pos++);
            if (c == '<') depth++;
            if (c == '>') depth--;
            if (c == ';' && depth == 0) return pos;
        }
        throw new IllegalArgumentException("Signature Java invalide : " + text);
    }

    /** Type lisible dans le rapport, sans noms de package ni annotations. */
    static String display(String signature) {
        char c = signature.charAt(0);
        if (c == '[') return display(signature.substring(1)) + "[]";
        if (c == 'T') return signature.substring(1, signature.length() - 1);
        if (c == '*') return "?";
        if (c == '+' || c == '-') return "? " + (c == '+' ? "extends " : "super ") + display(signature.substring(1));
        if (c != 'L') return Type.getType(signature).getClassName();
        int generic = signature.indexOf('<');
        String raw = signature.substring(1, generic < 0 ? signature.length() - 1 : generic);
        String simple = raw.substring(raw.lastIndexOf('/') + 1).replace('$', '.');
        return generic < 0 ? simple : simple + arguments(signature).stream().map(MoteurCopieContraintes::display)
                .collect(java.util.stream.Collectors.joining(", ", "<", ">"));
    }

    /** Regroupe les contraintes répétables sous leur type logique, pour permettre leur remplacement local. */
    private String family(AnnotationNode annotation) {
        Object value = value(annotation, "value");
        if (!(value instanceof List<?> list) || list.isEmpty() || !(list.getFirst() instanceof AnnotationNode nested)) return annotation.desc;
        if (list.stream().anyMatch(a -> !(a instanceof AnnotationNode n) || !n.desc.equals(nested.desc))) return annotation.desc;
        AnnotationNode repeatable = find(node(Type.getType(nested.desc).getInternalName()).visibleAnnotations, REPEATABLE);
        return repeatable != null && Type.getType(annotation.desc).equals(value(repeatable, "value")) ? nested.desc : annotation.desc;
    }

    /** Retire les contraintes copiées au passage précédent (propriété et éléments), le {@code @Valid} ajouté et leur {@link MarqueurMembreCopie}. */
    private static void clearCopied(Membre membre) {
        AnnotationNode marker = find(membre.invisibles(), MARQUEUR_MEMBRE);
        if (marker == null) return;
        Object value = value(marker, "value");
        if (!(value instanceof List<?> descriptors)) throw erreur("Marqueur de copie invalide : " + membre.libelle());
        if (membre.visibles() != null) membre.visibles().removeIf(a -> descriptors.contains(a.desc));
        membre.invisibles().removeIf(a -> a.desc.equals(MARQUEUR_MEMBRE) || descriptors.contains(a.desc));
        if (value(marker, "types") instanceof List<?> elements) {
            java.util.function.Predicate<TypeAnnotationNode> copiee = a -> a.typePath != null && elements.contains(a.typePath + "|" + a.desc);
            if (membre.typesVisibles() != null) membre.typesVisibles().removeIf(copiee);
            if (membre.typesInvisibles() != null) membre.typesInvisibles().removeIf(copiee);
        }
    }

    /**
     * Clone les contraintes sur le membre cible (liste RUNTIME ou CLASS selon la source), celles des éléments sur le même
     * élément, ajoute {@code @Valid} aux chemins {@code valides}, pose {@link MarqueurMembreCopie} et ajoute à
     * {@code expected}, pour {@link TamponCopieDto}, « membre|descripteur » ou « membre|chemin|descripteur » (élément).
     */
    private static void poser(Membre cible, List<AnnotationSource> selected, List<AnnotationSource> elements,
            List<String> valides, List<String> expected) {
        var injected = new ArrayList<String>();
        for (AnnotationSource annotation : selected) {
            AnnotationNode copy = cloneAnnotation(annotation.node());
            cible.liste(annotation.visible()).add(copy);
            injected.add(copy.desc);
            expected.add(cible.libelle() + "|" + copy.desc);
        }
        var types = new ArrayList<String>();
        for (AnnotationSource annotation : elements) {
            var source = (TypeAnnotationNode) annotation.node();
            var copy = new TypeAnnotationNode(cible.typeRef(), source.typePath, source.desc);
            source.accept(copy);
            cible.listeTypes(annotation.visible()).add(copy);
            types.add(chemin(annotation) + "|" + copy.desc);
            expected.add(cible.libelle() + "|" + chemin(annotation) + "|" + copy.desc);
        }
        for (String chemin : valides) {
            if (chemin.isEmpty()) {
                cible.liste(true).add(new AnnotationNode(VALID));
                injected.add(VALID);
                expected.add(cible.libelle() + "|" + VALID);
            } else {
                cible.listeTypes(true).add(new TypeAnnotationNode(cible.typeRef(), TypePath.fromString(chemin), VALID));
                types.add(chemin + "|" + VALID);
                expected.add(cible.libelle() + "|" + chemin + "|" + VALID);
            }
        }
        if (injected.isEmpty() && types.isEmpty()) return;
        AnnotationNode marker = new AnnotationNode(MARQUEUR_MEMBRE);
        marker.values = new ArrayList<>(List.of("value", injected));
        if (!types.isEmpty()) marker.values.addAll(List.of("types", types));
        cible.liste(false).add(marker);
    }

    /**
     * Forme canonique d'une valeur d'annotation, attributs triés par nom : deux contraintes de même clé sont
     * identiques ({@code @Size(min = 1, max = 5)} et {@code @Size(max = 5, min = 1)} comprises).
     */
    private static String cle(Object valeur) {
        if (valeur instanceof AnnotationNode annotation) {
            var paires = new TreeMap<String, String>();
            for (int i = 0; annotation.values != null && i < annotation.values.size(); i += 2) {
                paires.put((String) annotation.values.get(i), cle(annotation.values.get(i + 1)));
            }
            return "@" + annotation.desc + paires;
        }
        if (valeur instanceof List<?> liste) return liste.stream().map(MoteurCopieContraintes::cle).collect(Collectors.joining(",", "[", "]"));
        if (valeur instanceof String[] enumeration) return "enum " + enumeration[0] + "." + enumeration[1];
        if (valeur instanceof Type type) return "class " + type.getDescriptor();
        if (valeur instanceof String texte) return '"' + texte.replace("\\", "\\\\").replace("\"", "\\\"") + '"';
        if (valeur != null && valeur.getClass().isArray()) {
            var elements = new ArrayList<String>();
            for (int i = 0; i < Array.getLength(valeur); i++) elements.add(String.valueOf(Array.get(valeur, i)));
            return elements.toString();
        }
        return String.valueOf(valeur);
    }

    /** Noms courts pour les messages : {@code @NotNull, @Size, élément @NotNull, @Valid}. */
    private static String noms(List<AnnotationSource> annotations, List<AnnotationSource> elements, List<String> valides) {
        var noms = new ArrayList<String>();
        annotations.forEach(a -> noms.add("@" + simple(Type.getType(a.node().desc).getInternalName())));
        elements.forEach(a -> noms.add("élément @" + simple(Type.getType(a.node().desc).getInternalName())));
        valides.forEach(chemin -> noms.add(chemin.isEmpty() ? "@Valid" : "élément @Valid"));
        return String.join(", ", noms);
    }

    /**
     * Annotations des éléments du type porté ({@code List<@NotNull X>}), sans celles du type lui-même. Les chemins de
     * tableau ou de type imbriqué sont ignorés : en Java, {@code @NotNull String[]} annote aussi le type {@code String}.
     */
    private static List<AnnotationSource> elements(Membre membre) {
        return combine(membre.typesVisibles(), membre.typesInvisibles()).stream().filter(a -> {
            var type = (TypeAnnotationNode) a.node();
            int sort = new TypeReference(type.typeRef).getSort();
            return type.typePath != null && ELEMENT.matcher(type.typePath.toString()).matches()
                    && (sort == TypeReference.FIELD || sort == TypeReference.METHOD_RETURN);
        }).toList();
    }

    /** Chemin ASM de l'élément annoté : {@code 0;} = premier argument générique ({@code List<ici>}). */
    private static String chemin(AnnotationSource element) { return ((TypeAnnotationNode) element.node()).typePath.toString(); }

    /** Nom interne sans arguments génériques : {@code Ljava/util/List<…>;} donne {@code java/util/List}. */
    private static String brut(String signature) {
        int generic = signature.indexOf('<');
        return signature.substring(1, generic < 0 ? signature.length() - 1 : generic);
    }

    private static List<AnnotationSource> concat(List<AnnotationSource> first, List<AnnotationSource> second) {
        var result = new ArrayList<>(first);
        result.addAll(second);
        return result;
    }

    /** Nom simple d'une classe à partir de son nom interne : {@code cdad/.../Size$List} donne {@code Size.List}. */
    private static String simple(String internalName) {
        return internalName.substring(internalName.lastIndexOf('/') + 1).replace('$', '.');
    }

    /** Classe lue par nom interne, mise en cache. */
    private ClassNode node(String name) { return cache.computeIfAbsent(name, n -> read(reader.apply(n))); }
    static ClassNode read(byte[] bytes) {
        ClassNode node = new ClassNode(Opcodes.ASM9);
        new ClassReader(Objects.requireNonNull(bytes, "Bytecode source absent")).accept(node, 0);
        return node;
    }
    /** {@code true} si le bytecode est celui d'un DTO annoté {@link CopieContraintes}. */
    static boolean candidat(byte[] bytes) { return find(read(bytes).visibleAnnotations, CONFIGURATION) != null; }
    private static boolean instance(FieldNode field) { return (field.access & (Opcodes.ACC_STATIC | Opcodes.ACC_SYNTHETIC)) == 0; }
    /** {@code true} si la liste contient {@link CopieContraintes.Include} ou {@link CopieContraintes.Exclude}. */
    private static boolean configure(List<AnnotationNode> annotations) { return find(annotations, INCLUDE) != null || find(annotations, EXCLUDE) != null; }
    private static String signature(FieldNode field) { return field.signature == null ? field.desc : field.signature; }
    private static AnnotationNode cloneAnnotation(AnnotationNode annotation) { var copy = new AnnotationNode(annotation.desc); annotation.accept(copy); return copy; }
    static AnnotationNode find(List<AnnotationNode> nodes, String descriptor) { return safe(nodes).stream().filter(a -> a.desc.equals(descriptor)).findFirst().orElse(null); }
    /** Valeur d'un attribut d'annotation ASM ({@code values} alterne clé, valeur), ou {@code null}. */
    static Object value(AnnotationNode annotation, String key) {
        for (int i = 0; annotation.values != null && i < annotation.values.size(); i += 2) if (key.equals(annotation.values.get(i))) return annotation.values.get(i + 1);
        return null;
    }
    private static List<Type> types(AnnotationNode annotation, String key, List<Type> defaults) {
        Object value = value(annotation, key);
        return value instanceof List<?> list ? list.stream().map(Type.class::cast).toList() : defaults;
    }
    private static <A extends AnnotationNode> List<A> safe(List<A> annotations) { return annotations == null ? List.of() : annotations; }
    /** Annotation et sa liste d'origine : visible = rétention RUNTIME, sinon CLASS. */
    private record AnnotationSource(AnnotationNode node, boolean visible) {}
    private static List<AnnotationSource> all(Membre membre) { return combine(membre.visibles(), membre.invisibles()); }
    private static List<AnnotationSource> all(ClassNode type) { return combine(type.visibleAnnotations, type.invisibleAnnotations); }
    private static List<AnnotationSource> combine(List<? extends AnnotationNode> visible, List<? extends AnnotationNode> invisible) {
        var result = new ArrayList<AnnotationSource>();
        safe(visible).forEach(a -> result.add(new AnnotationSource(a, true)));
        safe(invisible).forEach(a -> result.add(new AnnotationSource(a, false)));
        return result;
    }
    private static String digest(Map<String, byte[]> classes) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            classes.forEach((name, bytes) -> { digest.update(name.getBytes(java.nio.charset.StandardCharsets.UTF_8)); digest.update(bytes); });
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException error) { throw new IllegalStateException(error); }
    }
    /**
     * Erreur de configuration d'un DTO, à lever avec {@code throw erreur(...)} : le compilateur sait ainsi
     * que le code qui suit n'est pas atteint (une méthode {@code void} qui lève masquerait un oubli de retour).
     */
    private static IllegalArgumentException erreur(String message) { return new IllegalArgumentException(message); }
}
