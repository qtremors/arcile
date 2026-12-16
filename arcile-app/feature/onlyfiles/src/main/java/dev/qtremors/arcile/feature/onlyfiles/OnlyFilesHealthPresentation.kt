package dev.qtremors.arcile.feature.onlyfiles

import dev.qtremors.arcile.core.presentation.UiText
import dev.qtremors.arcile.core.vault.domain.VaultHealthIssue
import dev.qtremors.arcile.core.vault.domain.VaultHealthSeverity

internal fun vaultHealthSeverityLabel(severity: VaultHealthSeverity): Int = when (severity) {
    VaultHealthSeverity.INFO -> R.string.onlyfiles_health_info
    VaultHealthSeverity.WARNING -> R.string.onlyfiles_health_warning
    VaultHealthSeverity.ERROR -> R.string.onlyfiles_health_error
}

internal fun vaultHealthIssueText(issue: VaultHealthIssue, orphanCount: Int): UiText = when (issue.code) {
    "orphan_objects" -> UiText.PluralResource(R.plurals.onlyfiles_health_orphans, orphanCount, listOf(orphanCount))
    // Named when the check knows the file, so the person can find it; never the internal object ID.
    "object_damage" -> issue.itemName?.let { UiText.StringResource(R.string.onlyfiles_health_object_damage_named, listOf(shortName(it))) }
        ?: UiText.StringResource(R.string.onlyfiles_health_object_damage)
    "missing_object" -> issue.itemName?.let { UiText.StringResource(R.string.onlyfiles_health_missing_object_named, listOf(shortName(it))) }
        ?: UiText.StringResource(R.string.onlyfiles_health_missing_object)
    else -> UiText.StringResource(when (issue.code) {
        "header_identity" -> R.string.onlyfiles_health_header_identity
        "header_damage" -> R.string.onlyfiles_health_header_damage
        "pending_transaction" -> R.string.onlyfiles_health_pending_transaction
        "directory_cycle" -> R.string.onlyfiles_health_directory_cycle
        "manifest_damage" -> R.string.onlyfiles_health_manifest_damage
        "object_damage" -> R.string.onlyfiles_health_object_damage
        "missing_object" -> R.string.onlyfiles_health_missing_object
        else -> R.string.onlyfiles_health_unknown_issue
    })
}

/** A long name keeps its start and its end, where the extension is, so a sentence stays readable. */
internal fun shortName(name: String, limit: Int = 48): String =
    if (name.length <= limit) name else name.take(limit - 21) + "\u2026" + name.takeLast(20)
