package com.bikemanager.architecture

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration
import com.lemonappdev.konsist.api.ext.list.withPackage
import com.lemonappdev.konsist.api.verify.assertFalse
import com.lemonappdev.konsist.api.verify.assertTrue
import org.junit.Test

/**
 * Règles d'architecture (Clean Architecture) vérifiées à chaque `./gradlew :shared:testDebugUnitTest`.
 *
 * Konsist lit les sources Kotlin, donc ces règles couvrent tous les source sets
 * de production du module (commonMain, androidMain, iosMain), pas seulement Android.
 *
 * Les références sont cherchées dans le **code** de chaque fichier (commentaires retirés),
 * pas seulement dans ses imports : un nom complet comme `com.bikemanager.ui.Foo()` sans
 * import est une dépendance comme une autre.
 *
 * Si une règle casse : ne l'assouplis pas, déplace le code dans la bonne couche.
 * Voir docs/ARCHITECTURE.md.
 */
class ArchitectureTest {

    private val production = Konsist.scopeFromProduction(moduleName = "shared")

    @Test
    fun `layers only depend on the layers they are allowed to`() {
        ALLOWED_LAYER_DEPENDENCIES.forEach { (layer, allowed) ->
            val forbidden = LAYERS - allowed - layer
            production.files
                .withPackage("$ROOT.$layer..")
                .assertFalse(
                    testName = "layer $layer does not depend on $forbidden",
                    additionalMessage = "La couche '$layer' ne peut dépendre que de $allowed " +
                        "(imports et noms complets compris).",
                ) { file -> forbidden.any { file.references("$ROOT.$it.") } }
        }
    }

    @Test
    fun `domain does not use platform or framework APIs`() {
        production.files
            .withPackage("$ROOT.domain..")
            .assertFalse(
                additionalMessage = "Le domain doit rester du Kotlin pur : déplace l'implémentation " +
                    "plateforme dans com.bikemanager.data et expose une interface dans le domain.",
            ) { file -> FORBIDDEN_IN_DOMAIN.any { file.references(it) } }
    }

    @Test
    fun `firebase is only used by the data layer and the composition root`() {
        production.files
            .filterNot { file -> FIREBASE_ALLOWED_IN.any { file.packagee?.name?.startsWith(it) == true } }
            .assertFalse(
                additionalMessage = "Firebase (Auth, Database, Crashlytics) ne sort pas de com.bikemanager.data : " +
                    "expose un port dans le domain et implémente-le dans data.",
            ) { file -> FIREBASE_PACKAGES.any { file.references(it) } }
    }

    @Test
    fun `data does not open screens`() {
        production.files
            .withPackage("$ROOT.data..")
            .assertFalse(
                additionalMessage = "La couche data écrit les fichiers et renvoie un résultat ; ouvrir une " +
                    "feuille de partage ou un écran est une action de la UI (voir ui.share.ShareSheet).",
            ) { file -> OPENS_SCREEN.containsMatchIn(file.code()) }
    }

    @Test
    fun `data repositories get the user from the session, not from AuthRepository`() {
        production.files
            .withPackage("$ROOT.data..")
            .filterNot { it.name == "AuthRepositoryImpl" }
            .assertFalse(
                additionalMessage = "Un repository de data lit l'uid via data.session.UserSession, pas via " +
                    "AuthRepository (port du domain pour les écrans de connexion).",
            ) { file -> AUTH_REPOSITORY.containsMatchIn(file.code()) }
    }

    @Test
    fun `firebase entry points are injected, not read statically`() {
        production.files
            .filterNot { it.packagee?.name?.startsWith("$ROOT.di") == true }
            .assertFalse(
                additionalMessage = "Firebase.auth / Firebase.database se déclarent une fois dans di (Koin) " +
                    "et s'injectent dans les constructeurs.",
            ) { file -> STATIC_FIREBASE_ENTRY.containsMatchIn(file.code()) }
    }

    @Test
    fun `ui only uses domain models`() {
        production.files
            .withPackage("$ROOT.ui..")
            .assertFalse(
                additionalMessage = "La UI passe par un ViewModel : elle n'utilise du domain que " +
                    "$ROOT.domain.model (pas de use case, repository ni port injecté).",
            ) { file -> file.referencedDomainPackages().any { it !in DOMAIN_ALLOWED_IN_UI } }
    }

    @Test
    fun `presentation only uses use cases, models and common types from the domain`() {
        production.files
            .withPackage("$ROOT.presentation..")
            .assertFalse(
                additionalMessage = "Un ViewModel n'appelle que des use cases : pas de repository ni de port " +
                    "(InvoiceRepository, NotificationScheduler…). Ajoute un use case.",
            ) { file -> file.referencedDomainPackages().any { it !in DOMAIN_ALLOWED_IN_PRESENTATION } }
    }

    @Test
    fun `util does not depend on any layer`() {
        production.files
            .withPackage("$ROOT.util..")
            .assertFalse(
                additionalMessage = "util est un noyau partagé sans dépendance : rien de domain, data, " +
                    "presentation ni ui. Ce qui en dépend appartient à une couche.",
            ) { file -> LAYERS.any { file.references("$ROOT.$it.") } }
    }

    @Test
    fun `viewmodels are not koin singletons`() {
        production.files
            .withPackage("$ROOT.di..")
            .assertFalse(
                additionalMessage = "Un ViewModel déclaré en single survit à l'écran et à la déconnexion : " +
                    "déclare-le avec viewModel { } (ou factory).",
            ) { file -> SINGLE_VIEWMODEL.containsMatchIn(file.code()) }
    }

    @Test
    fun `implementations live in the data layer`() {
        production.classes()
            .filter { it.name.endsWith("Impl") }
            .assertTrue(
                additionalMessage = "Une classe *Impl implémente un contrat du domain : elle va dans com.bikemanager.data.",
            ) { it.resideInPackage("$ROOT.data..") }
    }

    @Test
    fun `use cases live in the domain usecase package`() {
        production.classes()
            .filter { it.name.endsWith("UseCase") }
            .assertTrue { it.resideInPackage("$ROOT.domain.usecase..") }
    }

    private companion object {
        const val ROOT = "com.bikemanager"

        val LAYERS = setOf("domain", "data", "presentation", "ui")

        /**
         * Dépendances autorisées entre couches. `util` (noyau partagé, sans dépendance) et `di`
         * (composition root) ne sont pas des couches.
         */
        val ALLOWED_LAYER_DEPENDENCIES = mapOf(
            "domain" to emptySet(),
            "data" to setOf("domain"),
            "presentation" to setOf("domain"),
            "ui" to setOf("presentation", "domain"),
        )

        val DOMAIN_ALLOWED_IN_UI = setOf("$ROOT.domain.model")

        val DOMAIN_ALLOWED_IN_PRESENTATION = setOf(
            "$ROOT.domain.model",
            "$ROOT.domain.common",
            "$ROOT.domain.usecase",
        )

        val FIREBASE_PACKAGES = listOf("dev.gitlive.firebase", "com.google.firebase")

        val FIREBASE_ALLOWED_IN = listOf("$ROOT.data", "$ROOT.di")

        val FORBIDDEN_IN_DOMAIN = listOf(
            "android.",
            "androidx.",
            "platform.", // Kotlin/Native iOS (UIKit, Foundation, UserNotifications…)
            "java.",
            "javax.",
            "dev.gitlive.",
            "com.google.firebase.",
            "app.cash.sqldelight.",
            "org.jetbrains.compose.",
            "org.koin.",
        )

        val AUTH_REPOSITORY = Regex("""\bAuthRepository\b""")

        val STATIC_FIREBASE_ENTRY = Regex("""\bFirebase\.(auth|database)\b""")

        /** Feuille de partage ou écran ouvert depuis le code (Android chooser, UIKit). */
        val OPENS_SCREEN = Regex(
            """\bIntent\.createChooser\b|\bUIActivityViewController\b|\bpresentViewController\b|\btopViewController\b"""
        )

        /** `single { FooViewModel(...) }` ou `single<FooViewModel> { ... }`. */
        val SINGLE_VIEWMODEL = Regex("""\bsingle\s*(<\s*\w*ViewModel\w*\s*>\s*)?\{\s*\w*ViewModel\w*\s*\(""")

        val DOMAIN_PACKAGE_REFERENCE = Regex("""\b${Regex.escape("$ROOT.domain.")}[a-z]+""")

        val COMMENTS = Regex("""/\*[\s\S]*?\*/|//[^\n]*""")

        /** Le code du fichier sans commentaires ni déclaration de package. */
        fun KoFileDeclaration.code(): String =
            text.replace(COMMENTS, "").lines().filterNot { it.trimStart().startsWith("package ") }.joinToString("\n")

        /** Vrai si le code (imports compris, commentaires exclus) mentionne [prefix]. */
        fun KoFileDeclaration.references(prefix: String): Boolean {
            val escaped = Regex.escape(prefix)
            return Regex("""(?<![\w.])$escaped""").containsMatchIn(code())
        }

        /** Les sous-packages du domain (`com.bikemanager.domain.xxx`) mentionnés dans le code. */
        fun KoFileDeclaration.referencedDomainPackages(): Set<String> =
            DOMAIN_PACKAGE_REFERENCE.findAll(code()).map { it.value }.toSet()
    }
}
