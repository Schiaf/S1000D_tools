---
name: skill-junit
description: Écrit des tests JUnit exécutables pour le backend Java/Spring et identifie les cas limites ou lacunes de couverture. À utiliser quand l'utilisateur demande de tester une classe, un service, un contrôleur ou un repository Spring, ou de compléter ses tests JUnit backend.
---

# Objectif
Produire des tests JUnit exécutables couvrant les comportements métier du périmètre demandé, plus les cas limites réalistes manquants, sans modifier le code de production.

# Quand s'arrêter / Interdits
- Ne pas modifier le code de production sans accord explicite de l'utilisateur. Si un test révèle un bug, le signaler et s'arrêter sur ce point.
- Ne pas ajouter de dépendance Maven sans demande explicite. Utiliser uniquement celles déjà présentes dans `pom.xml`.
- Ne pas mocker le comportement interne d'une classe : mocker uniquement les frontières externes (base de données, appels HTTP, horloge). Une vérification `verify(...)` sur un appel interne est interdite si la sortie observable suffit.
- Ne pas écrire de test sans valeur métier (getters triviaux, assertions tautologiques, tests créés pour gonfler la couverture).
- Ne pas étendre le périmètre au frontend.
- S'arrêter quand les tests passent, ou après deux corrections échouées d'un même test. Dans ce cas, rapporter l'échec avec la sortie de la commande.

# Procédure
1. Lire uniquement le ou les fichiers cités et leurs tests existants. Vérifier dans `pom.xml` les bibliothèques de test disponibles.
2. Si l'utilisateur demande les lacunes : lister les méthodes publiques sans test, puis s'arrêter là si rien d'autre n'est demandé.
3. Dresser la liste des cas : nominal, erreurs attendues, bornes, valeurs nulles ou vides. Utiliser des données réalistes du domaine (identifiants de publication S1000D, dates, statuts).
4. Afficher brièvement la liste numérotée des cas (nom du test et comportement attendu) avant le code.
5. Écrire les tests dans `src/test/java/...` en miroir du package de la classe testée.
6. Nommer chaque méthode de test `comportement_condition_resultat`, en français ou en anglais selon les tests existants du module.
7. Exécuter avec PowerShell : `.\mvnw.cmd test -Dtest=<Classe>Test`.
8. En cas d'échec, distinguer l'erreur de test du bug de production. Corriger le test seulement si l'attendu était faux ; sinon appliquer la règle d'arrêt ci-dessus.
9. Relancer `.\mvnw.cmd test` sur le module pour vérifier l'absence de régression.

# Format de sortie attendu
Avant le code :
```
Cas couverts pour CommandeService :
1. creerCommande_stockSuffisant_retourneCommandeConfirmee : nominal
2. creerCommande_quantiteNulle_leveIllegalArgumentException : borne
```

Après exécution :
```
Tests ajoutés : src/test/java/.../CommandeServiceTest.java (2 tests)
Exécution : .\mvnw.cmd test -Dtest=CommandeServiceTest → 2 réussis, 0 échoué
Bugs de production suspectés : aucun
```
