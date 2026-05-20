package ui.theme

import androidx.compose.ui.graphics.Color

// ─────────────────────────────────────────────────────────────────────────────
// App-wide color palette
// ─────────────────────────────────────────────────────────────────────────────
object MazeColors {
    // Panel / chrome
    val Background       = Color(0xFF0D0D0D)
    val Surface          = Color(0xFF1A1A1A)
    val SurfaceElevated  = Color(0xFF242424)
    val Border           = Color(0xFF333333)
    val TextPrimary      = Color(0xFFE8E8E8)
    val TextSecondary    = Color(0xFF888888)
    val TextMuted        = Color(0xFF505050)
    val Accent           = Color(0xFF4FC3F7)    // light-blue highlight

    // ── Cell state colors (strict spec) ──────────────────────────────────────
    val CellOpen         = Color(0xFF0A0A0A)    // near-black — empty paths
    val CellWall         = Color(0xFF3D3D3D)    // gray — walls
    val CellPath         = Color(0xFF1B5E20)    // dark green — active path
    val CellPathBright   = Color(0xFF43A047)    // mid-green — glow effect
    val CellHead         = Color(0xFFE53935)    // red — frontier / head
    val CellHeadGlow     = Color(0xFFFF7043)    // orange-red glow
    val CellSolution     = Color(0xFF1565C0)    // deep blue — final solution
    val CellSolutionBright = Color(0xFF42A5F5)  // light blue — solution glow
    val CellVisited      = Color(0xFF252525)    // very dim white — tested cells
    val CellStart        = Color(0xFF00BCD4)    // cyan — start marker
    val CellEnd          = Color(0xFFFFD600)    // yellow — end marker

    // ── Status badge colors ───────────────────────────────────────────────────
    val StatusIdle       = Color(0xFF555555)
    val StatusSolving    = Color(0xFF1565C0)
    val StatusSolved     = Color(0xFF2E7D32)
    val StatusUnsolvable = Color(0xFFC62828)
    val StatusCancelled  = Color(0xFF6D4C41)

    // ── Log viewer ────────────────────────────────────────────────────────────
    val LogBackground    = Color(0xFF0D1117)
    val LogText          = Color(0xFF89D185)    // terminal green
    val LogTextDim       = Color(0xFF536F5B)
    val LogTextAccent    = Color(0xFF4FC3F7)
    val LogTextWarning   = Color(0xFFCF9C4A)
    val LogTextError     = Color(0xFFE06C75)
    val LogTextBench     = Color(0xFFD7BA7D)    // warm gold for benchmark blocks

    // ── Button palette ────────────────────────────────────────────────────────
    val BtnPrimary       = Color(0xFF1565C0)
    val BtnPrimaryHover  = Color(0xFF1976D2)
    val BtnDanger        = Color(0xFFC62828)
    val BtnDangerHover   = Color(0xFFD32F2F)
    val BtnNeutral       = Color(0xFF2D2D2D)
    val BtnNeutralHover  = Color(0xFF3D3D3D)
}
