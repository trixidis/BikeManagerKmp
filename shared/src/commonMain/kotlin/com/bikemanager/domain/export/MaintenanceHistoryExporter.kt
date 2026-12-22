package com.bikemanager.domain.export

import com.bikemanager.domain.common.Result
import com.bikemanager.domain.model.CountingMethod
import com.bikemanager.domain.model.Maintenance
import com.bikemanager.domain.model.ShareableFiles

/**
 * Génère l'historique des entretiens d'une moto en PDF, dans un fichier partageable.
 * Implémentation platform-specific (Android : android.graphics.pdf, iOS : UIGraphicsPDFRenderer).
 * Le partage lui-même (feuille de partage native) est fait par l'UI.
 */
interface MaintenanceHistoryExporter {
    /**
     * @param bikeName Nom de la moto, affiché en en-tête du document
     * @param countingMethod Unité (km ou heures) utilisée pour afficher la valeur de chaque entretien
     * @param maintenances Entretiens à inclure dans le document, dans l'ordre d'affichage souhaité
     * @return le PDF (`application/pdf`)
     */
    suspend fun export(
        bikeName: String,
        countingMethod: CountingMethod,
        maintenances: List<Maintenance>
    ): Result<ShareableFiles>
}
