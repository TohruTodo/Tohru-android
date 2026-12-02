package io.github.tohrutodo.tohru.sync

// A single change names its operation and file; several changes report one
// count per operation so the message says what happened, not just how many
// files moved.
internal fun changeScopeLabel(
    fileCount: Int,
    fileName: String?,
    kinds: Map<DirtyKind, Int>,
): String {
    val name = fileName?.substringAfterLast('/')
    if (fileCount == 1 && name != null) {
        val kind = kinds.entries.singleOrNull { it.value > 0 }?.key
        return kind?.let { "${it.commitLabel()} $name" } ?: name
    }
    val counts = mutableMapOf<DirtyKind, Int>()
    kinds.forEach { (kind, count) ->
        val bucket = if (kind == DirtyKind.UNTRACKED) DirtyKind.ADDED else kind
        counts[bucket] = (counts[bucket] ?: 0) + count
    }
    val summary = commitKindOrder.mapNotNull { kind ->
        counts[kind]?.takeIf { it > 0 }?.let { count -> "$count ${kind.commitLabel()}" }
    }
    if (summary.isNotEmpty()) return summary.joinToString(", ")
    return "$fileCount ${if (fileCount == 1) "file" else "files"}"
}

private val commitKindOrder = listOf(
    DirtyKind.MODIFIED,
    DirtyKind.ADDED,
    DirtyKind.MOVED,
    DirtyKind.REMOVED,
    DirtyKind.CONFLICTING,
)

private fun DirtyKind.commitLabel(): String = when (this) {
    DirtyKind.MODIFIED -> "modified"
    DirtyKind.ADDED, DirtyKind.UNTRACKED -> "added"
    DirtyKind.MOVED -> "moved"
    DirtyKind.REMOVED -> "deleted"
    DirtyKind.CONFLICTING -> "conflicting"
}
