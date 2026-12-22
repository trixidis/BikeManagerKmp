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
3. **Firebase reste dans `data`** (et `di`) : aucun `dev.gitlive.firebase` ni `com.google.firebase`
   ailleurs, `util` et `ui` compris.
4. **La UI n'utilise du domain que `domain.model`** : pas de use case, repository ou port
   injecté dans un Composable ; elle passe par son ViewModel.
5. **Un ViewModel n'utilise du domain que `domain.usecase`, `domain.model` et `domain.common`** :
   pas de repository ni de port (`InvoiceRepository`, `NotificationScheduler`…).
6. **`util` ne dépend d'aucune couche.**
7. **Pas de ViewModel en `single` Koin** : il survivrait à l'écran et à la déconnexion.
8. **Les `*Impl` vivent dans `data`.**
9. **Les `*UseCase` vivent dans `domain.usecase`.**
10. **`data` n'ouvre pas d'écran** : pas de `Intent.createChooser`, `UIActivityViewController`,
    `presentViewController` ni `topViewController`. Data écrit les fichiers (`ShareableFiles`) ; la UI
    les partage avec `ui.share.ShareSheet`.
11. **Les repositories de `data` ne dépendent pas d'`AuthRepository`** : ils lisent l'uid via
    `data.session.UserSession`. Seul `AuthRepositoryImpl` connaît l'authentification.
12. **`Firebase.auth` et `Firebase.database` sont injectés** : déclarés une fois dans `di`, jamais lus
    en statique dans une classe.

Konsist lit les sources : les fichiers `iosMain` sont vérifiés même si le test tourne sur la JVM.
Les règles 1 à 6 cherchent les références dans **le code**, commentaires exclus, pas seulement
dans les imports : un nom complet (`com.bikemanager.ui.Foo()`) sans import est détecté.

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
