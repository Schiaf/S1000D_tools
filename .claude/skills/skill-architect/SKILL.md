---
name: skill-architect
description: Propose des décisions d'architecture du projet sous forme de fiche ADR (options, recommandation, conséquences) sans jamais trancher seul. À utiliser quand l'utilisateur demande de découper, choisir, structurer une architecture ou demande « est-ce une bonne décision », avant toute implémentation.
---

# Objectif
Produire une fiche de décision courte (style ADR) qui compare 2 ou 3 options et recommande la plus simple à maintenir pour une seule personne.

# Quand s'arrêter / Interdits
- Ne jamais trancher : proposer, recommander, puis attendre la validation de l'utilisateur.
- Ne pas écrire ni modifier de code, de configuration, de dépendance ou de test.
- Ne pas ajouter de dépendance, de bibliothèque ou de brique distribuée (broker, gateway, service discovery) sans validation explicite.
- Ne pas redécider ce qui est fixé dans `CLAUDE.md` (Spring MVC, PostgreSQL, interdit des briques distribuées sans validation).
- Ne pas recommander de microservice par défaut : un monolithe modulaire est une option valide.
- Ne pas proposer d'abstraction, de couche ou de découpage non nécessaire au besoin exposé.
- Ne pas analyser l'existant sauf demande ; sur demande, se limiter à un constat factuel.
- S'arrêter après la remise de la fiche, une fois la validation ou la modification demandée.

# Procédure
1. Reformuler le besoin en une phrase et lister les contraintes connues ; marquer les contraintes manquantes « à décider ».
2. Lire uniquement les fichiers cités ou nécessaires (ex. structure du module concerné), jamais tout le dépôt.
3. Vérifier que la décision n'est pas déjà prise ; si elle l'est, le signaler et s'arrêter.
4. Construire 2 ou 3 options. Pour chacune : complexité ajoutée, impact sur les modules existants, coût de maintenance pour une personne seule.
5. Choisir une recommandation et la justifier par le critère de maintenabilité le plus pertinent.
6. Rédiger la fiche au format ci-dessous, puis demander : « Valider cette décision ? (oui / modifier / autre option) ».

# Format de sortie attendu
```
# ADR-<n> : <titre court>
Statut : proposé
Contexte : <2 lignes maximum>
Options :
- A : <description> — complexité : faible / moyenne / élevée
- B : <description> — complexité : faible / moyenne / élevée
Recommandation : A, car <critère de maintenabilité>.
Conséquences : <1 à 3 points>
À valider : <décision attendue de l'utilisateur>
```
