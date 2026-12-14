package com.patchgraph.vision

import com.patchgraph.data.db.PortEntity

data class QuickGridConfig(
    val rows: Int = 2,
    val colsPerRow: Int = 12,
    val startPortNumber: Int = 1,
    val originX: Float = 0.06f,
    val originY: Float = 0.34f,
    val gridWidth: Float = 0.88f,
    val gridHeight: Float = 0.36f
)

/**
 * Generates normalized [0f..1f] patch-panel port bounding boxes for the
 * Onboard Quick-Grid editor.
 */
object PortGridGenerator {

    fun generatePorts(
        panelId: String,
        config: QuickGridConfig
    ): List<PortEntity> {
        val safeRows = config.rows.coerceIn(1, 4)
        val safeCols = config.colsPerRow.coerceIn(1, 48)
        val safeWidth = config.gridWidth.coerceIn(0.15f, 0.98f)
        val safeHeight = config.gridHeight.coerceIn(0.10f, 0.90f)
        val safeOriginX = config.originX.coerceIn(0.01f, 1f - safeWidth)
        val safeOriginY = config.originY.coerceIn(0.01f, 1f - safeHeight)

        val cellW = safeWidth / safeCols
        val cellH = safeHeight / safeRows
        val boxW = (cellW * 0.82f).coerceAtLeast(0.015f)
        val boxH = (cellH * 0.78f).coerceAtLeast(0.03f)
        val padX = (cellW - boxW) * 0.5f
        val padY = (cellH - boxH) * 0.5f

        val result = ArrayList<PortEntity>(safeRows * safeCols)
        var currentNum = config.startPortNumber.coerceAtLeast(1)
        for (r in 0 until safeRows) {
            for (c in 0 until safeCols) {
                val label = currentNum.toString().padStart(2, '0')
                val x = (safeOriginX + c * cellW + padX).coerceIn(0f, 1f - boxW)
                val y = (safeOriginY + r * cellH + padY).coerceIn(0f, 1f - boxH)
                result.add(
                    PortEntity(
                        portId = "$panelId-port-$label",
                        panelId = panelId,
                        label = label,
                        normX = x,
                        normY = y,
                        normW = boxW,
                        normH = boxH
                    )
                )
                currentNum++
            }
        }
        return result
    }
}
