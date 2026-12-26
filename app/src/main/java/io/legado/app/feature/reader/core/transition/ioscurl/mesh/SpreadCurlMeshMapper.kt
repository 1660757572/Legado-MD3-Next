package io.legado.app.feature.reader.core.transition.ioscurl.mesh

/**
 * 双页中缝仿真（`MiddleHorizontal` + `doubleSided`）的批次角色与半页坐标映射。
 *
 * 双页网格以内核半页宽 `Wh = logicalWidth / 2` 生成（`CurlMeshInput.width = Wh`），与屏幕半页 1:1 等宽，
 * 不再做 0.5 横向压缩（压缩会把卷弧半径一并压扁成紧贴原页的硬折痕）：
 * - Forward（NEXT）：局部 `x ∈ [0, Wh]`，装订边在 `x = 0`，翻完纸背落在 `[-Wh, 0]`；
 * - Reverse（PREVIOUS）：局部 `x ∈ [0, Wh]`，装订边在 `x = Wh`，翻完纸背落在 `[Wh, 2Wh]`。
 *
 * 渲染时只做平移：Forward `x' = Wh + x`，Reverse `x' = x`，装订边恰好落在屏幕中缝 `Wh`，
 * 纸背在 `time = 1` 时 1:1 铺满对侧半屏，且正/背面材质坐标 `u / frame.width` 与纹理 U 映射一一对应。
 */
internal object SpreadCurlMeshMapper {
    enum class Role { FRONT, BACK, SHADE, OVERLAY }

    /**
     * 按 `DrawBatchAssembler.assemble` 的固定发射顺序分类：
     * 第一组连续 `mode == 3` 为正面曲面；其后出现的 `mode == 3` 为独立背面内容曲面；
     * `mode == 0` 为正面光影与底页投影；`mode == 12` 为纸背材质罩色。
     */
    fun classify(batches: List<CurlDrawBatch>): List<Role> {
        var frontGroupOpen = false
        var frontGroupFinished = false
        return batches.map { batch ->
            when (batch.mode) {
                0 -> {
                    if (frontGroupOpen) {
                        frontGroupOpen = false
                        frontGroupFinished = true
                    }
                    Role.SHADE
                }
                3 -> {
                    if (!frontGroupFinished) {
                        frontGroupOpen = true
                        Role.FRONT
                    } else {
                        Role.BACK
                    }
                }
                12 -> {
                    if (frontGroupOpen) {
                        frontGroupOpen = false
                        frontGroupFinished = true
                    }
                    Role.OVERLAY
                }
                else -> {
                    if (frontGroupOpen) {
                        frontGroupOpen = false
                        frontGroupFinished = true
                    }
                    Role.SHADE
                }
            }
        }
    }

    /** 半页宽网格逻辑横坐标到全屏双页逻辑坐标系的 1:1 平移映射（单位与 `logicalWidth` 一致，如 dp）。 */
    fun mapLogicalX(x: Float, logicalWidth: Float, forward: Boolean): Float =
        if (forward) x + logicalWidth * 0.5f else x

    /**
     * 双页模式下的纹理 U（输入与返回均为相对 `surfacePixelWidth` 的像素坐标单位，渲染器再乘
     * 纹理宽/`surfacePixelWidth` 归一化）。返回 `(纹理槽位, 变换后 u)`：
     * - 正面槽位 0 = 当前页快照：Forward 取右半（右栏 p+1），Reverse 取左半（左栏 p+0）；
     * - 背面槽位 1 = 目标页快照：Forward 取左半（next 左栏 p+2），Reverse 取右半（prev 右栏 p-1）。
     */
    fun mapFrontTextureU(u: Float, surfacePixelWidth: Float, forward: Boolean): Float {
        val norm = (u / surfacePixelWidth).toDouble()
        val mapped = if (forward) 0.5 * norm + 0.5 else 0.5 * norm
        return (mapped * surfacePixelWidth).toFloat()
    }

    fun mapBackTextureU(u: Float, surfacePixelWidth: Float, forward: Boolean): Float {
        val norm = (u / surfacePixelWidth).toDouble()
        val mapped = if (forward) 0.5 * (1.0 - norm) else 1.0 - 0.5 * norm
        return (mapped * surfacePixelWidth).toFloat()
    }
}
