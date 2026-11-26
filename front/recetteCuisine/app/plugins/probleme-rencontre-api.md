# Problème rencontré : $api et le plugin

Note perso, pour relire plus tard pourquoi `plugins/api.ts` existe.

## 1. Ce que je voulais

Une base `$api` créée une seule fois ( `creerApi();` ), au même endroit pour tout le monde
(`baseClientApi.ts` à l'époque, aujourd'hui découpé en `_creerApi.ts` et `useApi.ts`) :

```ts
export const $api = creerApi()
```

Elle porte le fonctionnement commun à tout le front : adresse du back, jeton, refresh (`useAuth.ts`).
Tout ce qui en a besoin l'importe :

```ts
import { $api } from './baseClientApi'
```

C'était simple (un seul `$api`, jamais recréé), et ça marchait dans le navigateur.

Je ne voyais pas l'intérêt d'un plugin, qui ajoutait un **va-et-vient** entre **deux dossiers**.
Le trajet de `$api` avec un plugin :

```
client-api/commun/_creerApi.ts creerApi()     fabrique $api
        ↓
plugins/api.ts                 creerApi()     l'exécute dans chaque bulle et range $api
        ↓
client-api/commun/useApi.ts    useApi()       relit le $api rangé (useNuxtApp().$api) 
                                              (notre "useFetch custome" final) 
        ↓
client-api/commun/factory…     getAll, get…   l'utilise
```
*(finalement mis en place aujourd'hui, expliquation après)*


On part de `client-api/`, on passe par `plugins/`, puis on revient dans `client-api/`.

## 2. Ce qui a planté 
*Si on utilise dirrectement _creerApi (au lieux de plugin/api) dans useApi*

L'accueil, construit par le serveur (SSR) : erreur 500 `NUXT_E1001`.

```
import de baseClientApi.ts → creerApi() → useAuth() → useState() → useNuxtApp()  ← lève l'erreur
```

`useNuxtApp()` cherche l'appli Nuxt en cours (la « bulle\* ») et n'en trouve aucune.

## 3. Pourquoi

Une valeur générée par une fonction exécutée en dehors d'une page ou d'un plugin
(par exemple `export const $api = creerApi()`) est créée **une seule fois** sur le serveur,
et donc partagée par tout le monde.

**Important à savoir** : un import ne réexécute pas le fichier.

```
1er import de baseClientApi.ts   → creerApi() s'exécute → $api créé 
imports suivants                 → rien ne s'exécute    → la même valeur $api, déjà créée
```

| Où | Partager une valeur |
|---|---|
| navigateur | un seul utilisateur : c'est voulu |
| serveur | un seul programme pour tous les visiteurs : ça mélange leurs données |

Exemple : `export const date = new Date()` donne la même heure à toutes les pages, jusqu'au redémarrage du serveur.

Nuxt crée donc une **bulle** (une appli Nuxt) par visite sur le serveur, et une seule dans le navigateur.
Un `use…` (`useState`, `useRuntimeConfig`, `useAuth`…) n'a le droit de s'exécuter que dans une bulle :
`<script setup>`, plugin ou middleware. Hors bulle, il ne sait pas pour quel visiteur écrire : erreur.

C'est un choix de conception, pas un bug : la doc parle d'éviter la « cross-request state pollution »
([Auto-imports, Vue and Nuxt Composables](https://nuxt.com/docs/4.x/guide/concepts/auto-imports)).

Dans mon cas, le jeton restait à `null` sur le serveur, donc sans danger. Mais Nuxt bloque par prévention.

**Comment l'erreur arrive exactement** : pour une visite, le serveur fait deux étapes.

```
1. charger le fichier de la page et ses imports   (une seule fois pour tout le serveur, bulle FERMÉE)
     → recette.ts → factory → baseClientApi.ts → export const $api = creerApi()
     → creerApi() → useAuth() → useState() → useNuxtApp() : aucune bulle ouverte → NUXT_E1001
2. ouvrir la bulle, exécuter le setup de la page, fermer la bulle   (à chaque visite)
```

`useState` ne vérifie ni le nom, ni la clé : il demande d'abord la bulle en cours à `useNuxtApp()`.
S'il n'y en a pas, l'erreur est levée tout de suite. Un `use…` dans le setup (étape 2) marche donc toujours ;
un `use…` exécuté au chargement d'un fichier (étape 1) plante toujours sur le serveur.

## 4. La solution : le plugin

Un plugin est une fonction que **Nuxt exécute lui-même dans chaque bulle** :
une fois dans le navigateur, une fois par visite sur le serveur.

```ts
// plugins/api.ts
export default defineNuxtPlugin(() => ({ provide: { api: creerApi() } }))
```

`$api` reste « global », mais pour un seul visiteur, jamais partagé entre visiteurs.
Ailleurs, on le récupère avec `useApi()`, **au début d'une fonction**, jamais en haut d'un fichier.

Le rangement aujourd'hui, un fichier par rôle :

| Fichier | Rôle | Importé par |
|---|---|---|
| `client-api/commun/_creerApi.ts` | `creerApi()` : fabrique `$api` (jeton, refresh) | **seulement** `plugins/api.ts` |
| `plugins/api.ts` | exécute `creerApi()` dans chaque bulle et range `$api` | personne (Nuxt l'exécute) |
| `client-api/commun/useApi.ts` | `useApi()` : relit le `$api` de la bulle, et les types `OptionsApi`, `Api` | la factory, les pages |
| `client-api/commun/useAuth.ts` | le jeton : connexion, refresh, déconnexion | `_creerApi.ts`, `session.client.ts` |

Le `_` devant `_creerApi.ts` signale un fichier privé : un simple signal pour le lecteur, rien ne bloque l'import.

## À retenir

- Un fichier ne s'exécute qu'au premier import ; les imports suivants réutilisent ses valeurs déjà créées.
- Pas de `use…` exécuté en dehors d'une fonction : uniquement dans un `<script setup>`, un plugin,
  un middleware, ou une fonction appelée depuis eux.
- Une valeur qui dépend du visiteur ou du moment (jeton, date…) ne se crée pas à l'import.
- Une vraie constante (`export const CHEMIN = '/recettes/'`) ne pose aucun problème.

---

\* **Bulle** : une boîte qui contient les données et l'état d'une appli Nuxt en marche
(les `useState`, la config, le cache des données, le `$api` du plugin…).

| Où | Combien de bulles | Durée de vie |
|---|---|---|
| navigateur | une par onglet | jusqu'au rechargement (F5, URL tapée) : une bulle neuve est alors créée |
| serveur | une par visite | le temps de construire la page, puis jetée |

- **Lien interne** (`NuxtLink`) : on reste dans la même bulle de l'onglet, l'état est conservé.
- **Rechargement** : nouvelle bulle ; l'état repart de ce que le serveur envoie, et le jeton revient grâce au refresh.
- **Pourquoi des bulles** : sur le serveur, chaque visiteur a sa boîte, et leurs données ne se mélangent jamais.

`useNuxtApp()` : fonction de Nuxt, dans le navigateur comme sur le serveur, qui renvoie la bulle en cours.
Tous les `use…` de Nuxt passent par lui ; sans bulle en cours, il lève l'erreur `NUXT_E1001`.
*Bulle = isolation du serveur pour la création des pages par client*