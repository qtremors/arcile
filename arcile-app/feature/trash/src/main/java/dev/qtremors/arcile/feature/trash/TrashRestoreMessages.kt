package dev.qtremors.arcile.feature.trash

import dev.qtremors.arcile.core.presentation.UiText
import dev.qtremors.arcile.core.storage.domain.RestoredTrashItem
import dev.qtremors.arcile.core.ui.R

/** One renamed item names its new name, so it can be found; more give counts. */
internal fun restoreSummaryMessage(restored: List<RestoredTrashItem>): UiText {
    val restoredCount = restored.size
    val conflictCount = restored.count { it.renamedForConflict }
    return when {
        restoredCount == 1 && conflictCount == 1 ->
            UiText.StringResource(R.string.trash_restored_as, listOf(restored.single().path.substringAfterLast('/')))
        conflictCount > 0 -> UiText.PluralResource(
            R.plurals.trash_restored_items_with_conflicts,
            restoredCount,
            listOf(restoredCount, conflictCount)
        )
        else -> UiText.PluralResource(R.plurals.trash_restored_items, restoredCount, listOf(restoredCount))
    }
}
