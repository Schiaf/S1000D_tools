---
name: skill-interview
description: Interroge l'utilisateur en questions courtes pour cadrer un besoin flou et produire une spécification validée avant toute implémentation. À utiliser quand l'utilisateur demande de clarifier, cadrer, préciser ou interviewer un besoin avant de coder, ou quand une demande de fonctionnalité manque d'objectif ou de limites.
---

# Objectif
Obtenir de l'utilisateur les réponses nécessaires pour produire une spécification courte, validée, avec des critères d'acceptation testables, avant toute écriture de code.

# Quand s'arrêter / Interdits
- Ne pas écrire ni modifier de code, de configuration ou de test.
- Ne pas trancher les décisions d'architecture, de librairie, de dépendance ou de modèle de données : les signaler comme points ouverts pour l'utilisateur.
- Ne pas inventer d'exigences. Une information absente reste une question ou un point ouvert.
- Poser au maximum 5 questions par tour, chacune courte et fermée quand c'est possible.
- Ne pas relancer plus d'une fois sur les mêmes points sans réponse : les marquer « à décider » dans la spécification.
- S'arrêter quand la spécification est validée explicitement par l'utilisateur. Ne passer au code que sur demande distincte.

# Procédure
1. Lire la demande. Ouvrir un fichier seulement s'il est cité ou indispensable pour formuler une question.
2. Identifier les blocs manquants parmi : objectif et valeur attendue, périmètre (inclus / exclu), utilisateurs ou acteurs, contraintes techniques imposées, critères d'acceptation, cas limites et données.
3. Poser les questions par bloc manquant. Pour chaque question, proposer une option recommandée entre parenthèses.
4. Attendre les réponses.
5. Rédiger la spécification au format ci-dessous, avec les points restants marqués « à décider ».
6. Demander une validation explicite : « Valider cette spécification ? (oui / modifier) ».

# Format de sortie attendu
Questions :
```
1. Objectif : quel résultat l'utilisateur final doit-il obtenir ? (ex. : suivre le statut d'une commande)
2. Périmètre : faut-il gérer l'annulation ? (recommandé : non, en V1)
3. Contraintes : des choix techniques sont-ils imposés ? (sinon je les signalerai pour décision)
```

Spécification validée :
```
Objectif : ...
Inclus : ...
Exclus : ...
Critères d'acceptation :
- Étant donné ..., quand ..., alors ...
Points à décider : ...
```
