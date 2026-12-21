# Architecture

BikeManager suit une Clean Architecture découpée par **packages** dans le module `shared`.
Ces règles sont **vérifiées automatiquement** par
`shared/src/androidUnitTest/kotlin/com/bikemanager/architecture/ArchitectureTest.kt` (Konsist),
qui tourne avec `./gradlew :shared:testDebugUnitTest`, donc en CI à chaque PR.

## Couches et dépendances autorisées

| Couche | Package | Peut dépendre de |
|---|---|---|
| Domain | `com.bikemanager.domain` | rien (Kotlin pur) |
| Data | `com.bikemanager.data` | domain |
| Presentation | `com.bikemanager.presentation` | domain |
| UI | `com.bikemanager.ui` | presentation, domain |

`util` (noyau partagé) et `di` (composition root Koin) ne sont pas des couches.

## Règles vérifiées

1. **Dépendances entre couches** : selon le tableau ci-dessus.
2. **Domain pur** : aucun import `android.*`, `androidx.*`, `platform.*` (iOS), `java.*`,
   Firebase, SQLDelight, Compose ou Koin dans `com.bikemanager.domain`, **quel que soit le
   source set** (`commonMain`, `androidMain`, `iosMain`).
3. **Les `*Impl` vivent dans `data`.**
4. **Les `*UseCase` vivent dans `domain.usecase`.**

Konsist lit les sources : les fichiers `iosMain` sont vérifiés même si le test tourne sur la JVM.

## Ajouter une fonctionnalité plateforme (notification, fichier, capteur…)

1. **Domain (`commonMain`)** : un modèle métier et une interface (ex. `NotificationScheduler`,
   `MaintenanceReminder`). Pas d'`expect/actual` dans le domain.
2. **Data (`androidMain` / `iosMain`)** : les implémentations `*Impl`, workers, notifiers…
   dans `com.bikemanager.data.<feature>`.
3. **Règle métier** (ex. « n'afficher le rappel que si la moto existe ») : un use case,
   appelé par l'implémentation plateforme.
4. **DI** : brancher l'implémentation dans `platformModule` (androidMain / iosMain).
5. **Textes** : dans `composeResources`, jamais en dur.

Exemple de référence : `domain/notification` + `data/notification`.

## Si un test d'architecture casse

N'assouplis pas la règle : déplace le code dans la bonne couche. Si une exception est
vraiment justifiée, discute-la d'abord et documente-la ici.
