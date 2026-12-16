package dev.qtremors.arcile.feature.storagecleaner.ui

import dev.qtremors.arcile.core.storage.domain.CleanerCandidate
import dev.qtremors.arcile.core.storage.domain.CleanerGroup
import dev.qtremors.arcile.core.storage.domain.CleanerGroupType
import dev.qtremors.arcile.core.storage.domain.CleanerRiskLevel

/**
 * Duplicate sets with the copy to keep first: the oldest, which is most likely the original.
 * The card titles each set by it, and select all leaves it behind.
 */
internal fun duplicateSets(candidates: List<CleanerCandidate>): List<List<CleanerCandidate>> =
    candidates.groupBy { it.duplicateGroupKey ?: it.absolutePath }.values
        .filter { it.size > 1 }
        .map { set ->
            set.sortedWith(
                compareBy<CleanerCandidate> { it.lastModified }
                    .thenBy { it.name.length }
                    .thenBy { it.absolutePath }
            )
        }

/** Version families, newest first, so select all leaves the newest behind. */
internal fun versionFamilies(candidates: List<CleanerCandidate>): List<List<CleanerCandidate>> =
    candidates.groupBy { it.filenameVersionMetadata?.familyKey ?: it.absolutePath }.values
        .filter { it.size > 1 }
        .map { family -> family.sortedBy { it.filenameVersionMetadata?.newestFirstIndex ?: 0 } }

/**
 * What select all picks in a group: every low and medium risk file, except one file per
 * duplicate set or version family, so one tap never trashes every copy of something.
 */
internal fun selectAllPaths(group: CleanerGroup): Set<String> {
    val kept = when (group.type) {
        CleanerGroupType.Duplicates -> duplicateSets(group.candidates).map { it.first().absolutePath }
        CleanerGroupType.FilenameVersions -> versionFamilies(group.candidates).map { it.first().absolutePath }
        else -> emptyList()
    }.toSet()
    return group.candidates
        .filterNot { it.riskLevel == CleanerRiskLevel.High || it.absolutePath in kept }
        .mapTo(linkedSetOf()) { it.absolutePath }
}
