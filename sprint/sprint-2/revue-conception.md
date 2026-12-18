# Sprint-2 : revues de conception avant code (T-QA-C1, T-QA-C2, T-QA-C3)

- Auteur : dev-qualite, le 2026-12-18, en lecture seule.
- Ce document : recopié par l'orchestrateur, avec les décisions de l'utilisateur.
- Référence obligatoire pour dev-api et dev-tests au sprint-2.
- Les critères sont dans `criteres-proposes.md`.

## Décisions de l'utilisateur (2026-12-18)

| N° | Décision |
|---|---|
| Q1-1 (P-5) | Le libellé du 409 de repli, pour un conflit de version détecté hors du service, est « Modification concurrente, veuillez réessayer ». `fieldErrors` est vide et un log WARN est émis. |
| Q1-2 | Pas de test HTTP de bout en bout pour US-13 C2. Les tests du contrôleur (T2) et l'intégration au niveau du service (T3) suffisent. |
| Q1-3 | Un changement de statut simultané à l'affectation du même colis n'est pas détecté. C'est hors périmètre, à signaler en Sprint Review comme limite connue. |
| Q2-1 | « `routeDate` antérieure à la date du jour » est contrôlé par une contrainte Bean Validation `@NotBeforeToday`, dont le validateur reçoit la `Clock` injectée. Les erreurs du corps se cumulent. |
| Q2-2 | Un colis à la fois déjà affecté et dans un statut incompatible reçoit le message « déjà affecté », en priorité. |
| Q2-3 | Les erreurs de la liste `trackingNumbers` se cumulent dans `fieldErrors` : taille supérieure à 50, doublons et éléments mal formés. |
| Q2-4 | `@NoDuplicates` ignore les null : `[null, null]` ne donne que les erreurs `trackingNumbers[i]`. |

## T-QA-C1 : concurrence (US-13 C1 à C4, US-10 C7)

1. **Champ `@Version`.**
   - Sur `Parcel` : `@Version @Column(name = "version", nullable = false) private Long version;`, sans getter public, et `ParcelResponse` reste inchangé (9 champs).
   - Même champ sur `DeliveryRoute`.
2. **Incrément de la version du colis.**
   - Il est automatique : tout changement de statut accepté modifie l'entité (`status` et `updatedAt`).
3. **Exceptions dédiées.**
   - Les deux exceptions héritent de `BusinessRuleViolationException`, et le gestionnaire 409 existant les traite.
   - `parcel/ParcelConcurrentUpdateException(String trackingNumber)` : « Modification concurrente du colis {tn}, veuillez réessayer ».
   - `route/RouteConcurrentUpdateException(Long routeId)` : « Modification concurrente de la tournée {id}, veuillez réessayer ».
   - Ne pas les nommer `ConcurrentModificationException`, un nom qui existe déjà dans `java.util`.
4. **Dans `ParcelService.changeStatus` : forcer l'écriture et traduire le conflit dans le service.**
   ```java
   parcel.applyStatus(targetStatus, changedAt);
   parcelRepository.save(parcel);
   try {
       parcelRepository.flush();
   } catch (OptimisticLockingFailureException ex) {
       throw new ParcelConcurrentUpdateException(trackingNumber);
   }
   trackingEventRepository.save(new TrackingEvent(...)); // seulement après un flush réussi
   ```
   - Capturer `OptimisticLockingFailureException`, classe mère de l'exception concrète.
   - Toujours relancer l'exception métier, ne jamais l'avaler : la transaction est déjà marquée rollback-only.
   - Ne PAS utiliser `saveAndFlush(parcel)` : `ParcelServiceChangeStatusTest` vérifie `save(parcel)` aux lignes 120 et 282.
   - Un `flush()` non vérifié est compatible avec `InOrder`. P-6 : aucune adaptation des mocks n'est nécessaire.
5. **US-13 C3.**
   - L'événement est enregistré après un `flush` réussi.
   - Le rollback de `@Transactional` couvre aussi un échec au commit.
6. **Repli dans `GlobalExceptionHandler`.**
   - `@ExceptionHandler(OptimisticLockingFailureException.class)` renvoie un 409 « Modification concurrente, veuillez réessayer », avec `fieldErrors` vide et un log WARN.
   - Ce message n'expose ni le nom de classe ni l'id technique.
7. **Dans `RouteService.assignParcels`, même schéma** : `saveAndFlush(route)` dans un `try/catch`, qui lève `RouteConcurrentUpdateException(routeId)`. Ici `saveAndFlush` est permis : il n'y a pas de test antérieur.

Tests déterministes, sans threads :
- **T1, service Mockito.**
  - Préparation : `doThrow(new ObjectOptimisticLockingFailureException(Parcel.class, 1L)).when(parcelRepository).flush()`.
  - Vérifications : le message exact, puis `verify(trackingEventRepository, never()).save(any())`.
  - Faire de même pour la tournée avec `saveAndFlush`.
- **T2, `@WebMvcTest`.**
  - Le service mocké lève l'exception.
  - Vérifications : 409, message exact, `fieldErrors` vide. Tester aussi le repli.
- **T3, `@SpringBootTest` + `TransactionTemplate`.**
  - Dans une transaction externe : charger le colis (version 0), puis appeler `changeStatus(IN_TRANSIT)` dans une transaction `REQUIRES_NEW` validée (version 1).
  - Appeler ensuite `changeStatus(CANCELLED)` dans la transaction externe : il utilise l'instance périmée en cache, et le service lève l'exception métier.
  - Vérifications :
    - le statut est IN_TRANSIT ;
    - l'historique ne contient que CREATED et IN_TRANSIT, sans CANCELLED.
  - Faire de même pour la tournée (US-10 C7).
- **T4, `@DataJpaTest`.**
  - La version vaut 0 à la création, puis 1 après un changement de statut suivi d'un `flush`.
  - La lire en JPQL (`select p.version from Parcel p where ...`), sans getter ajouté pour les tests.

## T-QA-C2 : affectation et capacité (US-07, US-08, US-09, US-10)

1. **Modèle.**
   - `courier/Courier` :
     - `id` IDENTITY ;
     - `firstName` et `lastName` (50 caractères) ;
     - `maxCapacityKg` en `BigDecimal(6,2)`.
   - `route/DeliveryRoute` :
     - `id` IDENTITY ;
     - `@ManyToOne(LAZY, optional = false) courier` ;
     - `routeDate` ;
     - `totalWeightKg` en `BigDecimal(6,2)` **stocké**, initialisé à 0.00 ;
     - `@Version Long version` ;
     - `@UniqueConstraint(name = "uk_delivery_route_courier_date", columnNames = {"courier_id", "route_date"})`.
   - Lien colis-tournée : entité de jointure `route/RouteParcel` :
     - `@ManyToOne route` et `@ManyToOne parcel` ;
     - `@UniqueConstraint(name = "uk_route_parcel_parcel", columnNames = "parcel_id")`.
     - Aucune clé étrangère sur `Parcel`.
   - `trackingNumbers` est obtenu par une requête du repository, triée en base par `trackingNumber`. Pas de collection LAZY sur `DeliveryRoute`, puisque `open-in-view=false`.
2. **Version de la tournée.**
   - `totalWeightKg` est stocké : chaque affectation modifie la ligne, et `@Version` s'incrémente au `flush`.
   - Ne pas utiliser `OPTIMISTIC_FORCE_INCREMENT`, qui n'agit qu'au commit.
   - Seul point d'écriture : la méthode package-private `DeliveryRoute.addLoad(BigDecimal)`.
3. **US-08 C5.**
   - Le service vérifie au préalable `existsByCourierIdAndRouteDate` : 409 avec le message exact de C5.
   - En cas de course, la contrainte lève une `DataIntegrityViolationException`, que le gestionnaire existant traduit en « Conflit de données ». Ne pas la convertir dans le service.
4. **US-08 C2 et C4.**
   - Contrainte `@NotBeforeToday` dans `common/`.
   - Son validateur reçoit la `Clock` par son constructeur, via la fabrique de validateurs de Spring.
   - Le 400 précède toujours le 404 du livreur.
5. **`AssignParcelsRequest` (US-09 C2).**
   ```java
   @NotEmpty(message = "La liste des numéros de suivi est obligatoire et ne doit pas être vide")
   @Size(max = 50, message = "La liste des numéros de suivi ne doit pas dépasser 50 éléments")
   @NoDuplicates(message = "La liste des numéros de suivi contient des doublons")
   List<@ValidTrackingNumber String> trackingNumbers
   ```
   - Ajouter `ElementType.TYPE_USE` au `@Target` de `@ValidTrackingNumber`, sans changer son comportement.
   - `@NoDuplicates` est un nouveau validateur, qui ignore les null.
   - Le champ attendu dans `fieldErrors` est `trackingNumbers[i]` : dev-tests en vérifie le nom exact.
6. **`RouteService.assignParcels` (`@Transactional`) : l'ordre exact des contrôles (US-09 C6, US-10 C6).**
   1. 400 sur le corps : traité par `@Valid`. Un `routeId` non numérique donne aussi 400, par la branche `TypeMismatch`, à conserver.
   2. `findById` de la tournée : sinon 404 « Tournée introuvable : {id} ».
   3. **Première boucle**, complète : résoudre tous les colis dans l'ordre de la liste. Le premier inconnu donne 404 avec `ParcelNotFoundException`. `findByTrackingNumberIn` suivi d'une `Map` est acceptable.
   4. **Seconde boucle**, dans l'ordre de la liste : le premier colis fautif donne un 409.
      - Le contrôle « déjà affecté » passe AVANT celui du statut (Q2-2).
      - Les statuts autorisés sont définis à un seul endroit : `EnumSet.of(CREATED, IN_TRANSIT)` dans `RouteService`.
   5. Capacité : si `route.totalWeightKg + Σ weightKg` dépasse `courier.maxCapacityKg` (comparaison par `compareTo`), 409.
   6. Écriture :
      - `route.addLoad(somme)`, puis `saveAndFlush(route)` dans un `try/catch`, qui lève `RouteConcurrentUpdateException` ;
      - ENSUITE `routeParcelRepository.saveAll(...)` ;
      - une violation de `uk_route_parcel_parcel` donne 409 « Conflit de données ».
   - Aucune écriture n'a lieu avant l'étape 6 : c'est le tout-ou-rien. Le statut et les événements des colis ne sont pas modifiés.
   - Les deux boucles sont séparées pour l'exemple de C6 : un colis déjà affecté placé AVANT un colis inconnu donne quand même 404.
7. **Message de capacité (US-10 C5).**
   - Format : `value.stripTrailingZeros().toPlainString()`, porté par `CapacityExceededException(BigDecimal total, BigDecimal max)`.
   - À proscrire : `String.format("%.2f")` et `toString()` après `stripTrailingZeros`, qui donne « 1E+2 ».
8. **Calculs.** Tout est en `BigDecimal` : `reduce(BigDecimal.ZERO, BigDecimal::add)`, et `compareTo`, jamais `equals`.

Points de vigilance :
- Le validateur qui reçoit la `Clock` exige un bean `Clock` dans les slices `@WebMvcTest` : `@Import` ou une `@TestConfiguration` avec `Clock.fixed`.
- Une date mal formée fait échouer Jackson avant Bean Validation : seule l'erreur « Valeur invalide ou mal formée » est alors renvoyée.
- `courierId` de la réponse : `route.getCourier().getId()`.

## T-QA-C3 : retards (US-11)

1. **`parcel/LatenessPolicy`** (public, `@Component`, `Clock` injecté). Elle fournit :
   - `LocalDate today()` ;
   - `Set<ParcelStatus> nonTerminalStatuses()`, dérivé de `ParcelStatus.isTerminal()` ;
   - `long daysLate(LocalDate expected, LocalDate today)`.

   Pas de `isLate(Parcel)` tant qu'US-12 n'en a pas besoin.
2. `today` est calculé une seule fois par requête.
3. **Repository :** `findByExpectedDeliveryDateBeforeAndStatusIn(LocalDate today, Collection<ParcelStatus> statuses)`, avec une comparaison stricte.
4. **Tri en Java :** `Comparator.comparingLong(LateParcelResponse::daysLate).reversed().thenComparing(LateParcelResponse::trackingNumber)`.
5. **Endpoint :** `@GetMapping("/late")` dans `ParcelController`, qui appelle `ParcelService.findLateParcels()` (`@Transactional(readOnly = true)`).
   - Le littéral `/late` est prioritaire sur `/{trackingNumber}`.
   - DTO : `LateParcelResponse(trackingNumber, status, expectedDeliveryDate, long daysLate)`.
6. **Tests C3 :** `Clock.fixed(instant, ClockConfig.APPLICATION_ZONE)`, jamais `ZoneOffset.UTC`.
