# Sprint-2 : critères proposés par le product-owner et arbitrages

- Date : 2026-12-18.
- Source : rapport du product-owner au Sprint Planning du sprint-2, recopié par l'orchestrateur.
- Statut : en attente de validation du Sprint Planning par l'utilisateur.
- Le Product Backlog (`backlog/product-backlog.json`) n'est pas encore à jour : backlog-mcp n'est pas connecté à la session.

## Arbitrages de l'utilisateur (2026-12-18)

- **Périmètre :** US-07, US-08, US-09, US-10, US-11 et US-13, soit 19 points.
- **US-12** (indicateurs, LOW, 5 points) est reportée au sprint-3.
- **A-1 :** verrouillage optimiste `@Version`, avec un 409. S'applique au colis (US-13) et à la tournée (US-10 C7).
- **A-2 :** statu quo. Un commentaire vide ou composé d'espaces est accepté tel quel ; pas d'US-14.
- **US-09 C8** (tournée passée) : hors périmètre.

## Conventions déjà en place

- Format `ApiError` :
  - 400 : « Requête invalide », avec `fieldErrors[{field, message}]` ;
  - valeur non convertible : « Valeur invalide ou mal formée » ;
  - 404 et 409 : message métier, `fieldErrors` vide.
- `ObjectOptimisticLockingFailureException` n'est pas gérée aujourd'hui : elle tombe dans le gestionnaire générique et donne un 500. Il faut un gestionnaire dédié qui renvoie un 409.
- La branche `TypeMismatch` du gestionnaire générique devient atteignable avec des id numériques dans le chemin. Les critères US-07 C5, US-08 C6 et US-09 C3 en dépendent : **elle ne doit pas être retirée** lors du refactoring A-4.

Légende : [=] critère inchangé, [R] reformulé, [+] ajouté.

## US-07 Créer un livreur (HIGH, 2 points)

- **C1 [R]** Étant donné une requête POST /api/couriers avec :
  - `firstName` et `lastName` non vides, non composés uniquement d'espaces, de 50 caractères au plus ;
  - `maxCapacityKg` strictement supérieur à 0, au plus 1000, avec 2 décimales au plus ;

  quand je crée le livreur, alors :
  - la réponse est 201 avec un en-tête `Location: /api/couriers/{id}` ;
  - le JSON contient exactement `id`, `firstName`, `lastName` et `maxCapacityKg` ;
  - les bornes 0.01 et 1000 sont acceptées.
- **C2 [R]** Étant donné un `firstName` ou un `lastName` absent, vide, composé uniquement d'espaces ou de plus de 50 caractères, quand je crée le livreur, alors :
  - la réponse est 400 « Requête invalide » ;
  - `fieldErrors` contient le champ avec son message exact :
    - `firstName` : « Le prénom du livreur est obligatoire » ou « Le prénom du livreur ne doit pas dépasser 50 caractères » ;
    - `lastName` : « Le nom du livreur est obligatoire » ou « Le nom du livreur ne doit pas dépasser 50 caractères » ;
  - aucun livreur n'est enregistré.
- **C3 [R]** Étant donné un `maxCapacityKg` invalide, quand je crée le livreur, alors la réponse est 400, `fieldErrors` contient `maxCapacityKg` avec le message ci-dessous, et aucun livreur n'est enregistré :
  - absent : « La capacité maximale est obligatoire » ;
  - nul ou négatif : « La capacité maximale doit être strictement supérieure à 0 » ;
  - supérieur à 1000 : « La capacité maximale ne doit pas dépasser 1000 kg » ;
  - plus de 2 décimales : « La capacité maximale doit comporter au plus 2 décimales » ;
  - non numérique : « Valeur invalide ou mal formée ».
- **C4 [+]** Étant donné plusieurs champs invalides dans la même requête, quand je crée le livreur, alors :
  - la réponse est 400 avec une entrée `fieldErrors` par champ invalide (ordre non garanti) ;
  - aucun livreur n'est enregistré.
- **C5 [R]** Étant donné un livreur existant, quand j'appelle GET /api/couriers/{id}, alors la réponse est 200 avec les 4 champs de C1.
  - Un id inconnu (ex. 999) donne 404 « Livreur introuvable : 999 ».
  - Un id non numérique donne 400 « Requête invalide ».

## US-08 Créer une tournée (HIGH, 3 points)

- **C1 [R]** Étant donné un livreur existant, quand j'appelle POST /api/routes avec `courierId` et `routeDate` (AAAA-MM-JJ, égale ou postérieure à la date du jour à Paris, fournie par la `Clock` injectée), alors :
  - la réponse est 201 avec un en-tête `Location: /api/routes/{id}` ;
  - le JSON contient exactement `id`, `courierId`, `routeDate`, `trackingNumbers` (liste vide) et `totalWeightKg` (égal à 0 en comparaison numérique) ;
  - une `routeDate` égale à la date du jour est acceptée.
- **C2 [R]** Étant donné un corps invalide, quand je crée la tournée, alors la réponse est 400 « Requête invalide » et aucune tournée n'est créée. `fieldErrors` contient une entrée par champ invalide :
  - `courierId` absent : « Le livreur est obligatoire » ;
  - `routeDate` absente : « La date de tournée est obligatoire (format AAAA-MM-JJ) » ;
  - `routeDate` mal formée : « Valeur invalide ou mal formée » ;
  - `routeDate` antérieure à la date du jour : « La date de tournée ne peut pas être antérieure à la date du jour ».
- **C3 [+]** Étant donné une horloge fixée à 2027-03-09T23:30:00Z (soit le 2027-03-10 à 00:30 à Paris), quand je crée une tournée :
  - au 2027-03-10, alors la réponse est 201 ;
  - au 2027-03-09, alors la réponse est 400.
- **C4 [R]** Étant donné un `courierId` inconnu (ex. 999), quand je crée la tournée, alors la réponse est 404 « Livreur introuvable : 999 » et aucune tournée n'est créée. Étant donné en même temps une `routeDate` invalide et un `courierId` inconnu, alors la réponse est 400.
- **C5 [R]** Étant donné un livreur ayant déjà une tournée à la même `routeDate`, quand je crée une seconde tournée, alors :
  - la réponse est 409 « Une tournée existe déjà pour le livreur {id} à la date {AAAA-MM-JJ} » ;
  - aucune tournée n'est créée ;
  - l'unicité (livreur, `routeDate`) est garantie par une contrainte en base, dont la violation donne 409 « Conflit de données ».
- **C6 [R]** Étant donné une tournée existante, quand j'appelle GET /api/routes/{id}, alors la réponse est 200 avec les 5 champs de C1, et `trackingNumbers` est trié par ordre croissant.
  - Un id inconnu donne 404 « Tournée introuvable : {id} ».
  - Un id non numérique donne 400 « Requête invalide ».

## US-09 Affecter des colis à une tournée (HIGH, 5 points)

- **C1 [R]** Étant donné une tournée existante et des colis aux statuts CREATED ou IN_TRANSIT non encore affectés, quand j'appelle POST /api/routes/{routeId}/parcels avec `{"trackingNumbers": [...]}`, alors :
  - la réponse est 200 avec la tournée au format de US-08 C6 (colis ajoutés, `totalWeightKg` recalculé) ;
  - le statut des colis est inchangé ;
  - aucun événement de suivi n'est ajouté.
- **C2 [R]** Étant donné une liste invalide, quand j'appelle l'affectation, alors la réponse est 400 « Requête invalide » avec l'erreur suivante dans `fieldErrors` :
  - liste absente ou vide : champ `trackingNumbers`, « La liste des numéros de suivi est obligatoire et ne doit pas être vide » ;
  - plus de 50 éléments : champ `trackingNumbers`, « La liste des numéros de suivi ne doit pas dépasser 50 éléments » (50 éléments sont acceptés) ;
  - doublons : champ `trackingNumbers`, « La liste des numéros de suivi contient des doublons » ;
  - élément null, vide ou mal formé : champ `trackingNumbers[i]`, « Le numéro de suivi doit respecter le format MT suivi de 10 chiffres ».
- **C3 [R]** Étant donné une ressource introuvable ou un identifiant non valide, quand j'appelle l'affectation, alors :
  - un `routeId` inconnu donne 404 « Tournée introuvable : {id} » ;
  - un `trackingNumber` inconnu donne 404 « Colis introuvable : {tn} » (le premier inconnu dans l'ordre de la liste) ;
  - un `routeId` non numérique donne 400 « Requête invalide ».
- **C4 [R]** Étant donné un colis refusé pour une raison métier, quand j'appelle l'affectation, alors la réponse est 409 :
  - colis déjà affecté à une tournée (celle-ci ou une autre) : « Colis déjà affecté à une tournée : {tn} » ;
  - colis dans un statut autre que CREATED ou IN_TRANSIT : « Statut incompatible avec une affectation : {tn} ({STATUT}) ».
- **C5 [=]** Étant donné une requête dont au moins un colis est refusé (400, 404 ou 409), quand l'affectation échoue, alors :
  - aucun colis de la requête n'est affecté (tout ou rien) ;
  - `totalWeightKg` est inchangé, ce que vérifie un GET.
- **C6 [+]** Ordre des contrôles : 400 (corps), puis 404 tournée, puis 404 colis, puis 409 affectation ou statut (premier colis fautif dans l'ordre de la liste), puis 409 capacité (US-10). Seule la première erreur est renvoyée.
  - Exemple : une liste avec un colis inconnu et un colis déjà affecté donne 404.
  - Avec un `routeId` non numérique et un corps invalide, seul le code 400 est garanti, pas le contenu de `fieldErrors`.
- **C7 [+]** Un colis ne peut appartenir qu'à une seule tournée.
  - Une contrainte en base le garantit (test `@DataJpaTest`).
  - Une violation lors d'affectations simultanées donne 409.
- ~~C8~~ : hors périmètre (arbitrage du 2026-12-18).

## US-10 Vérifier la capacité en poids du livreur (HIGH, 3 points)

- **C1 [=]** Règle : la somme des `weightKg` déjà affectés plus la somme des `weightKg` demandés doit être inférieure ou égale au `maxCapacityKg` du livreur.
- **C2 [=]** Capacité de 100 kg, tournée chargée de 80 kg : l'affectation d'un colis de 20 kg donne 200 et `totalWeightKg` = 100.
- **C3 [=]** Capacité de 100 kg, tournée chargée de 80 kg : l'affectation d'un colis de 20.01 kg donne :
  - 409 « Capacité dépassée : 100.01 kg pour une capacité de 100 kg » ;
  - aucun colis affecté ;
  - `totalWeightKg` qui reste 80.
- **C4 [=]** Capacité de 0.3 kg et tournée vide : l'affectation de 0.1 kg et 0.2 kg en une seule requête est acceptée (calcul en `BigDecimal`).
- **C5 [+]** Les nombres du message de C3 sont écrits sans exposant, avec un point comme séparateur et sans zéro non significatif, quelle que soit la locale.
  - Exemples : 100.00 donne « 100 kg », 150.50 donne « 150.5 kg ».
  - Un test vérifie ce format sous `Locale.FRANCE`.
- **C6 [+]** Étant donné une requête où un colis est refusé par US-09 (400, 404, ou 409 affectation ou statut) et où le poids dépasse aussi la capacité, alors c'est l'erreur de US-09 qui est renvoyée.
- **C7 [+]** La tournée porte un numéro de version (`@Version`). Étant donné une affectation fondée sur une version périmée de la tournée (modification concurrente simulée), alors :
  - la réponse est 409 « Modification concurrente de la tournée {id}, veuillez réessayer » ;
  - aucun colis n'est affecté.

## US-11 Identifier les colis en retard (MEDIUM, 3 points)

- **C1 [R]** Règle : un colis est en retard si et seulement si :
  - son `expectedDeliveryDate` est strictement antérieure à la date du jour à Paris (`LocalDate.now(clock)`) ;
  - et son statut n'est pas terminal.

  `daysLate` = `ChronoUnit.DAYS` entre `expectedDeliveryDate` et la date du jour.
- **C2 [R]** Avec une horloge au 2027-03-10 :
  - un colis IN_TRANSIT prévu le 2027-03-09 a `daysLate` = 1 ;
  - un colis IN_TRANSIT prévu le 2027-03-10 n'est pas en retard ;
  - un colis DELIVERED prévu le 2027-03-01 n'est pas en retard ;
  - un colis IN_TRANSIT prévu le 2026-12-31 a `daysLate` = 69.
- **C3 [+]** Pour un colis IN_TRANSIT prévu le 2027-03-09 :
  - avec une horloge à 2027-03-09T23:30:00Z (00:30 à Paris le 2027-03-10), il est en retard avec `daysLate` = 1 ;
  - avec une horloge à 2027-03-09T22:30:00Z (23:30 à Paris le 2027-03-09), il n'est pas en retard.
- **C4 [+]** Test paramétré, pour un colis prévu la veille :
  - CREATED, IN_TRANSIT, OUT_FOR_DELIVERY et DELIVERY_FAILED sont en retard ;
  - DELIVERED, RETURNED et CANCELLED ne le sont pas.
- **C5 [R]** GET /api/parcels/late renvoie 200 avec une liste d'éléments contenant exactement `{trackingNumber, status, expectedDeliveryDate, daysLate}`.
  - La liste est triée par `daysLate` décroissant, puis `trackingNumber` croissant.
  - Le segment `late` n'est pas traité comme un numéro de suivi : la réponse n'est pas un 400 de format.
- **C6 [=]** Sans colis en retard, la réponse est 200 avec une liste vide.

## US-13 Protéger le changement de statut d'un colis contre les accès concurrents (HIGH, 3 points) - nouvelle

En tant que responsable d'exploitation, je souhaite que deux changements de statut simultanés d'un même colis ne puissent pas être acceptés tous les deux, afin que l'historique de suivi reste cohérent.

- **C1** Le colis porte un numéro de version (`@Version`), incrémenté à chaque changement de statut accepté. Ce numéro n'est pas exposé : la réponse de US-03 garde exactement ses 9 champs.
- **C2** Étant donné deux mises à jour du même colis fondées sur la même version (modification concurrente simulée), quand la seconde est traitée, alors :
  - la réponse est 409 « Modification concurrente du colis {tn}, veuillez réessayer » ;
  - le statut est celui de la première mise à jour.
- **C3** Étant donné un refus 409 pour modification concurrente, quand je consulte l'historique, alors aucun événement n'a été ajouté par la requête refusée.
- **C4** Étant donné des changements de statut successifs, sans concurrence, alors :
  - les comportements de US-05 et US-06 sont inchangés ;
  - les tests existants passent sans que leurs assertions soient modifiées.

## US-12 Calculer les indicateurs de performance : reportée au sprint-3

Les critères gelés proposés pour US-12 seront repris au Sprint Planning du sprint-3.

## Choix non spécifiés proposés par le PO (à valider)

1. Deux livreurs homonymes sont autorisés.
2. Les id des livreurs et des tournées sont numériques, générés par la base et exposés.
3. Un en-tête `Location` est renvoyé sur les 201 de US-07 et US-08.
4. Pas de borne haute sur `routeDate` ni sur `expectedDeliveryDate`.
5. `trackingNumbers` d'une tournée est trié par ordre croissant.
6. Hors MVP : pas de désaffectation, pas de modification ni de suppression de livreur ou de tournée.
7. L'affectation ne change pas le statut du colis et n'ajoute pas d'événement de suivi.
8. Les nombres du message de capacité sont écrits sans zéro non significatif.
9. GET /api/parcels/late n'a ni pagination ni filtre.
10. Un élément null dans `trackingNumbers` reçoit le même message que le format invalide.
11. Problème 8 du sprint-1 : avec un identifiant et un corps invalides en même temps, seul le code 400 est garanti. La règle s'étend aux nouvelles routes.
