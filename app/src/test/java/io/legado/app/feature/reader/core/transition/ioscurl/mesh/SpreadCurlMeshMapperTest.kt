package io.legado.app.feature.reader.core.transition.ioscurl.mesh

import io.legado.app.feature.reader.core.transition.ioscurl.control.CurlControl
import io.legado.app.feature.reader.core.transition.ioscurl.control.CurlTiming
import io.legado.app.feature.reader.core.transition.ioscurl.model.CurlBinding
import io.legado.app.feature.reader.core.transition.ioscurl.model.CurlConfig
import io.legado.app.feature.reader.core.transition.ioscurl.model.CurlDirection
import io.legado.app.feature.reader.core.transition.ioscurl.model.CurlKind
import io.legado.app.feature.reader.core.transition.ioscurl.model.CurlPoint
import io.legado.app.feature.reader.core.transition.ioscurl.model.CurlRect
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpreadCurlMeshMapperTest {
    private fun fakeBatch(mode: Int) = CurlDrawBatch(2, mode, 3, true, 4, 4, ByteArray(256), null, CurlRect(0.0, 0.0, 1.0, 1.0))

    @Test
    fun classifySeparatesFrontGroupAndBackGroupInDrawOrder() {
        val batches = listOf(0, 3, 3, 3, 0, 0, 3, 3, 12, 12).map(::fakeBatch)
        val roles = SpreadCurlMeshMapper.classify(batches)
        assertEquals(SpreadCurlMeshMapper.Role.SHADE, roles[0])
        assertEquals(listOf(1, 2, 3), roles.indices.filter { roles[it] == SpreadCurlMeshMapper.Role.FRONT })
        assertEquals(listOf(6, 7), roles.indices.filter { roles[it] == SpreadCurlMeshMapper.Role.BACK })
        assertEquals(listOf(8, 9), roles.indices.filter { roles[it] == SpreadCurlMeshMapper.Role.OVERLAY })
    }

    @Test
    fun logicalXMappingPlacesEndpointsOnExpectedScreenHalves() {
        val w = 800f
        // Forward: local front [0, w] -> right half [w/2, w]; local verso [-w, 0] -> left half [0, w/2]
        assertEquals(400f, SpreadCurlMeshMapper.mapLogicalX(0f, w, true), 0.01f)
        assertEquals(800f, SpreadCurlMeshMapper.mapLogicalX(w, w, true), 0.01f)
        assertEquals(0f, SpreadCurlMeshMapper.mapLogicalX(-w, w, true), 0.01f)
        assertEquals(400f, SpreadCurlMeshMapper.mapLogicalX(0f, w, true), 0.01f)
        // Reverse: local front [0, w] -> left half [0, w/2]; local verso [w, 2w] -> right half [w/2, w]
        assertEquals(0f, SpreadCurlMeshMapper.mapLogicalX(0f, w, false), 0.01f)
        assertEquals(400f, SpreadCurlMeshMapper.mapLogicalX(w, w, false), 0.01f)
        assertEquals(800f, SpreadCurlMeshMapper.mapLogicalX(2 * w, w, false), 0.01f)
    }

    @Test
    fun settledBackTextureUMapsTargetHalfWithoutMirroring() {
        val w = 800.0
        val h = 1000.0
        val mesh = CurlMesh()
        for (direction in listOf(CurlDirection.Forward, CurlDirection.Reverse)) {
            val forward = direction == CurlDirection.Forward
            val config = CurlConfig(
                w, h,
                CurlPoint(if (forward) w * 0.9 else w * 0.1, h * 0.85),
                CurlBinding.MiddleHorizontal, direction, CurlKind.Manual, doubleSided = true,
            )
            val ep = CurlControl.endpoints(config)
            // At settled end, back side must cover target half with monotonically increasing texture u.
            val frame = mesh.build(
                CurlMeshInput(ep.to.renderValues(), w, h, 2.0, frontEnabled = true, backEnabled = true),
                coalesceTriangleStrips = false,
            )
            val roles = SpreadCurlMeshMapper.classify(frame.batches)
            val backIndices = frame.batches.indices.filter { roles[it] == SpreadCurlMeshMapper.Role.BACK }
            assertTrue(backIndices.isNotEmpty())
            for (idx in backIndices) {
                val b = frame.batches[idx]
                val bb = ByteBuffer.wrap(b.vertices).order(ByteOrder.LITTLE_ENDIAN)
                val pts = (0 until b.vertexCount).map { k ->
                    val at = k * 64
                    val x = SpreadCurlMeshMapper.mapLogicalX(bb.getFloat(at), w.toFloat(), forward).toDouble()
                    val u = SpreadCurlMeshMapper.mapBackTextureU(bb.getFloat(at + 16), frame.width.toFloat(), forward) / frame.width
                    x to u.toDouble()
                }
                assertTrue(pts.all { it.first in -2.0..(w + 2.0) })
                for (a in pts.indices) for (c in a + 1 until pts.size) {
                    val dx = pts[a].first - pts[c].first
                    val du = pts[a].second - pts[c].second
                    if (kotlin.math.abs(dx) > 3.0) assertTrue("u must increase with screen x on flat verso", dx * du > 0.0)
                }
            }
        }
    }

    @Test
    fun midTurnInterpolationKeepsFrontAndBackWithinViewportBounds() {
        val w = 800.0
        val h = 1000.0
        val mesh = CurlMesh()
        for (direction in listOf(CurlDirection.Forward, CurlDirection.Reverse)) {
            val forward = direction == CurlDirection.Forward
            val config = CurlConfig(
                w, h,
                CurlPoint(if (forward) w * 0.9 else w * 0.1, h * 0.85),
                CurlBinding.MiddleHorizontal, direction, CurlKind.Manual, doubleSided = true,
            )
            val ep = CurlControl.endpoints(config)
            var previousBackMax = -Double.MAX_VALUE
            var previousBackMin = Double.MAX_VALUE
            for (step in 0..20) {
                val p = step / 20.0
                val values = CurlTiming.interpolate(ep.from, ep.to, CurlControl.type(config), true, p, 0.4)
                val frame = mesh.build(CurlMeshInput(values, w, h, 2.0), coalesceTriangleStrips = false)
                val roles = SpreadCurlMeshMapper.classify(frame.batches)
                var backMax = -Double.MAX_VALUE
                var backMin = Double.MAX_VALUE
                for ((i, b) in frame.batches.withIndex()) {
                    if (roles[i] == SpreadCurlMeshMapper.Role.OVERLAY) continue
                    assertTrue(b.vertexCount > 0)
                    val bb = ByteBuffer.wrap(b.vertices).order(ByteOrder.LITTLE_ENDIAN)
                    for (k in 0 until b.vertexCount) {
                        val x = SpreadCurlMeshMapper.mapLogicalX(bb.getFloat(k * 64), w.toFloat(), forward)
                        if (roles[i] == SpreadCurlMeshMapper.Role.BACK) {
                            if (x > backMax) backMax = x.toDouble()
                            if (x < backMin) backMin = x.toDouble()
                        }
                    }
                }
                val hasBack = backMax > -Double.MAX_VALUE / 2 && backMin < Double.MAX_VALUE / 2
                if (hasBack && previousBackMax > -Double.MAX_VALUE / 2) {
                    // Forward: leading back edge sweeps left toward spine; Reverse: sweeps right.
                    // Tolerance 2px covers tiny paper-lip rounding while preventing regressions.
                    if (forward) assertTrue("back leading edge must advance left: $backMax > $previousBackMax", backMax <= previousBackMax + 2.0)
                    else assertTrue("back leading edge must advance right: $backMin < $previousBackMin", backMin >= previousBackMin - 2.0)
                }
                if (hasBack) {
                    previousBackMax = backMax
                    previousBackMin = backMin
                }
                if (step == 20) {
                    assertTrue("verso must be present at settled state", hasBack)
                    if (forward) {
                        assertEquals(0.0, backMin, 2.0)
                        assertEquals(w / 2, backMax, 2.0)
                    } else {
                        assertEquals(w / 2, backMin, 2.0)
                        assertEquals(w, backMax, 2.0)
                    }
                }
            }
        }
    }
}
