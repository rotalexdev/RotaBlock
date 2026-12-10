package dev.rotalex.rotablock.shared

internal sealed interface WorkspaceLayout {
    data object Single : WorkspaceLayout

    data class Side(val outlineWidthDp: Int) : WorkspaceLayout
}

internal fun workspaceLayout(widthDp: Int): WorkspaceLayout = when {
    widthDp < COMPACT_LIMIT_DP -> WorkspaceLayout.Single
    widthDp < EXPANDED_LIMIT_DP -> WorkspaceLayout.Side(MEDIUM_OUTLINE_WIDTH_DP)
    else -> WorkspaceLayout.Side(EXPANDED_OUTLINE_WIDTH_DP)
}

private const val COMPACT_LIMIT_DP = 600
private const val EXPANDED_LIMIT_DP = 840
private const val MEDIUM_OUTLINE_WIDTH_DP = 200
private const val EXPANDED_OUTLINE_WIDTH_DP = 244
