# CLAUDE.md

## 1. Autorité et architecture
- Décisions d'architecture, choix de librairies, dépendances (Maven/Gradle, npm), modèles de données, découpages de modules et stratégies techniques sont **exclusivement tranchés par l'utilisateur**.
- Aucune initiative architecturale implicite : en cas de doute ou d'options viables multiples, **pose la question et attends la validation**. Signale explicitement tout impact sur l'architecture existante.

## 2. Agile & sprints
- Cycle Agile en sprints courts. **Chaque fin de sprint livre un incrément fonctionnel, testable et utilisable** (pas de code mort, d'ébauche ou d'infrastructure non câblée).
- Privilégie les vertical slices de bout en bout. Reste strictement dans le périmètre du sprint : pas de sur-ingénierie ni d'optimisation prématurée.

## 3. Stack et design
- **Backend** : Java + Spring, architecture **MVC** claire (contrôleurs/endpoints, services métier, accès aux données, modèles/DTO), organisation **microservices** (services découplés, responsabilités délimitées, contrats d'API explicites).
- **Garde-fous microservices** : aucune brique distribuée (broker de messages, service discovery, API gateway, synchronisation complexe) sans validation explicite. Chaque microservice reste autonome et lançable en local.
- **Base de données** : **PostgreSQL**. Modèles, requêtes, index et migrations pensés pour PostgreSQL ; aucun partitionnement/répartition de bases ni outil de migration non validé.
- **Contrats API Back/Front** : faire valider le contrat (endpoints, méthodes HTTP, payloads JSON, codes et format d'erreur uniforme) **avant** d'implémenter contrôleur Spring et client React, pour garantir la cohérence DTO Java ↔ structures front.
- **Frontend** : React, **desktop-first responsive** : optimisé d'abord pour l'ordinateur, s'adapte proprement à tablette et mobile (pas de débordement horizontal, navigation et actions utilisables sur mobile).
- **États UI** : gérer systématiquement chargement, erreur et absence de données sur chaque appel API. Aucune dépendance npm ni bibliothèque UI sans validation.

## 4. Code Java & Javadoc
- Conventions Java standard : `PascalCase` (classes, interfaces, enums), `camelCase` (méthodes, variables, paramètres), `UPPER_SNAKE_CASE` (constantes), indentation cohérente, imports explicites (aucun `.*`).
- Code clair, lisible, modulaire, maintenable, idiomatique pour la version Java cible du projet.
- **Javadoc** sur les types publics et les méthodes/constructeurs publics ou clés : rôle, `@param`, `@return`, `@throws` si pertinent. Pas de Javadoc creuse ni répétant le nom de la méthode.
- **Commentaires** : uniquement le *pourquoi* (règle métier non évidente, contrainte technique, choix validé). Aucun commentaire qui répète le code.
- Comportement déterministe (ordre des collections et des traitements) et gestion propre des exceptions.

## 5. Tests (cas d'usage réels)
- Tests = scénarios métier, parcours complets, règles concrètes et cas limites réalistes. Jamais de tests artificiels, tautologiques ou écrits pour gonfler la couverture.
- Nommer chaque test d'après le scénario métier ou le comportement attendu, avec des jeux de données réalistes et cohérents avec le domaine.
- Éviter le mocking excessif qui masquerait un problème d'intégration ou de comportement.

## 6. Méthode de travail
- Lecture ciblée : explorer uniquement les fichiers et le microservice concernés, pas tout le dépôt.
- Avant tout changement structurant : exposer brièvement le plan et les points de décision en attente d'arbitrage.
- Changements ciblés, concis, vérifiables, faciles à relire et à tester.
- Signaler factuellement toute contradiction ou hypothèse non vérifiée.

## 7. Environnement Windows
- **Python non installé** : ne jamais utiliser `python` ni `python3`, ni pour éditer des fichiers ni pour automatiser une tâche.
- Modifier les fichiers avec Edit/Write. Commandes projet (`mvnw`, `npm`, `npx vitest`) via **PowerShell**, pas Git Bash (vitest échoue sous Git Bash).

## 8. Autorisations
- Ne jamais lire le dossier `Historique`.

## 9. Routage vers les skills
- Créer, améliorer ou auditer un skill → `skill-creator`
- Cadrer un besoin flou avant implémentation → `skill-interview`
- Décisions d'architecture Java/Spring → `skill-architect`
- Implémentation Java/Spring minimale (YAGNI) → `skill-java-dev`
- Tests JUnit backend → `skill-junit`
- Relire le code → `skill-review`
