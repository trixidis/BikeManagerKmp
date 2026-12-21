package com.bikemanager.architecture

import com.lemonappdev.konsist.api.Konsist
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
                    additionalMessage = "La couche '$layer' ne peut dépendre que de $allowed.",
                ) { file ->
                    file.imports.any { import -> forbidden.any { import.name.startsWith("$ROOT.$it.") } }
                }
        }
    }

    @Test
    fun `domain does not use platform or framework APIs`() {
        production.files
            .withPackage("com.bikemanager.domain..")
            .assertFalse(
                additionalMessage = "Le domain doit rester du Kotlin pur : déplace l'implémentation " +
                    "plateforme dans com.bikemanager.data et expose une interface dans le domain.",
            ) { file ->
                file.imports.any { import -> FORBIDDEN_IN_DOMAIN.any { import.name.startsWith(it) } }
            }
    }

    @Test
    fun `implementations live in the data layer`() {
        production.classes()
            .filter { it.name.endsWith("Impl") }
            .assertTrue(
                additionalMessage = "Une classe *Impl implémente un contrat du domain : elle va dans com.bikemanager.data.",
            ) { it.resideInPackage("com.bikemanager.data..") }
    }

    @Test
    fun `use cases live in the domain usecase package`() {
        production.classes()
            .filter { it.name.endsWith("UseCase") }
            .assertTrue { it.resideInPackage("com.bikemanager.domain.usecase..") }
    }

    private companion object {
        const val ROOT = "com.bikemanager"

        val LAYERS = setOf("domain", "data", "presentation", "ui")

        /**
         * Dépendances autorisées entre couches. `util` (noyau partagé) et `di` (composition root)
         * ne sont pas des couches et restent libres.
         */
        val ALLOWED_LAYER_DEPENDENCIES = mapOf(
            "domain" to emptySet(),
            "data" to setOf("domain"),
            "presentation" to setOf("domain"),
            "ui" to setOf("presentation", "domain"),
        )

        val FORBIDDEN_IN_DOMAIN = listOf(
            "android.",
            "androidx.",
            "platform.", // Kotlin/Native iOS (UIKit, Foundation, UserNotifications…)
            "java.",
            "javax.",
            "dev.gitlive.",
            "app.cash.sqldelight.",
            "org.jetbrains.compose.",
            "org.koin.",
        )
    }
}
