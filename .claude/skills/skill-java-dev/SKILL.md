---
name: skill-java-dev
description: Implémente strictement le besoin demandé en Java/Spring backend avec un code concis et idiomatique. À utiliser quand l'utilisateur demande d'écrire, d'ajouter ou de modifier du code Java (service, contrôleur, repository, DTO, entité, correctif).
---

# Objectif
Livrer uniquement le code Java nécessaire au besoin demandé, sans rien ajouter d'autre.

# Quand s'arrêter / Interdits
- Aucune abstraction, interface, classe de base ou paramètre « au cas où » : une interface n'est créée que si plusieurs implémentations existent ou sont demandées.
- Aucun refactoring, renommage ou reformatage hors du périmètre demandé.
- Aucune nouvelle dépendance ni modification d'architecture sans accord explicite : s'arrêter et poser la question.
- Aucun contrat d'API inventé : le proposer et attendre la validation.
- Pas de tests (renvoyer vers `skill-junit`), pas de frontend.
- Ambiguïté ou plusieurs options viables : demander, ne pas trancher.
- S'arrêter dès que le code compile et couvre le besoin.

# Procédure
1. Lire uniquement les fichiers et le microservice concernés ; repérer les conventions locales (packages, DTO, gestion d'erreurs).
2. Réutiliser les classes existantes ; écrire le minimum qui satisfait le besoin.
3. Appliquer les conventions Java et la Javadoc de `CLAUDE.md`.
4. Vérifier la compilation : `.\mvnw.cmd compile` (PowerShell).

# Format de sortie attendu
Le code des fichiers créés ou modifiés, puis au plus 3 lignes, uniquement si nécessaire :
```
Fichiers : src/main/java/.../CommandeService.java (modifié)
À valider : <décision ou hypothèse en attente>
```
Aucune explication du code, aucun récapitulatif.
