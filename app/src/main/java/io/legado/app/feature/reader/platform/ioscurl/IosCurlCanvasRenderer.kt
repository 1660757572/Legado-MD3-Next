package io.legado.app.feature.reader.platform.ioscurl

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.BlendMode
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorSpace
import android.graphics.Mesh
import android.graphics.MeshSpecification
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import androidx.annotation.RequiresApi
import io.legado.app.feature.reader.core.transition.ioscurl.math.BinaryMath
import io.legado.app.feature.reader.core.transition.ioscurl.mesh.SpreadCurlMeshMapper
import io.legado.app.feature.reader.core.transition.ioscurl.mesh.CurlDrawBatch
import io.legado.app.feature.reader.core.transition.ioscurl.mesh.CurlMeshFrame
import io.legado.app.feature.reader.core.transition.ioscurl.model.CurlRect
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** HWUI fast path for page snapshots recorded over a full opaque background. */
@RequiresApi(34)
internal class IosCurlCanvasRenderer(val current: Bitmap, val target: Bitmap) {
    private val pages = arrayOf(current, target)
    private val shaders = pages.map { BitmapShader(it, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP) }
    // mode 12 在纸面不透明（s0.a = 1）时 GLES 输出为 tint；配白色纹理与 MODULATE 得到 tint * 1 = tint。
    private val whiteShader = BitmapShader(
        Bitmap.createBitmap(intArrayOf(Color.WHITE), 1, 1, Bitmap.Config.ARGB_8888),
        Shader.TileMode.CLAMP, Shader.TileMode.CLAMP,
    )
    private val paint = Paint().apply {
        color = Color.WHITE
        isFilterBitmap = true
        isDither = false
    }
    private val bounds = RectF(0f, 0f, current.width.toFloat(), current.height.toFloat())
    private val specification = MeshSpecification.make(
        arrayOf(
            MeshSpecification.Attribute(MeshSpecification.TYPE_FLOAT2, 0, "xy"),
            MeshSpecification.Attribute(MeshSpecification.TYPE_FLOAT2, 8, "uv"),
            MeshSpecification.Attribute(MeshSpecification.TYPE_FLOAT4, 16, "tint"),
        ),
        32,
        arrayOf(
            MeshSpecification.Varying(MeshSpecification.TYPE_FLOAT2, "uv"),
            MeshSpecification.Varying(MeshSpecification.TYPE_FLOAT4, "tint"),
        ),
        "Varyings main(const Attributes a){Varyings v;v.position=a.xy;v.uv=a.uv;v.tint=a.tint;return v;}",
        "float2 main(const Varyings v,out float4 color){color=v.tint;return v.uv;}",
        ColorSpace.get(ColorSpace.Named.SRGB),
        MeshSpecification.ALPHA_TYPE_PREMULTIPLIED,
    )

    /**
     * [opaquePageBackground] is the host's full-page background contract, not Bitmap.hasAlpha.
     * Partial underlays and translucent pages require the existing GL compositing path.
     */
    fun draw(
        canvas: Canvas,
        frame: CurlMeshFrame,
        width: Double,
        height: Double,
        turningTexture: Int,
        underTexture: Int,
        underlays: List<Pair<Int, CurlRect>>,
        opaquePageBackground: Boolean,
        spreadNext: Boolean? = null,
    ) {
        require(canvas.isHardwareAccelerated)
        require(canDraw(width, height, underlays, opaquePageBackground, spreadNext))
        val logicalWidth = width.toFloat()
        val logicalHeight = height.toFloat()
        val roles = if (spreadNext != null) SpreadCurlMeshMapper.classify(frame.batches) else null
        // Validate and allocate before painting, so unsupported packets cannot leave a partial page.
        val meshes = frame.batches.mapIndexed { index, batch ->
            require(batch.primitive == 2 && batch.blendFunction == 3 && batch.blendEnabled &&
                (batch.mode == 0 || batch.mode == 3 || batch.mode == 12))
            // 双页保留 OVERLAY（mode 12）折叠明暗过渡层，GLES 中它叠在纸背 curve 上让折弧呈现圆润弧线而非硬切边。
            if (batch.count == 0) null else {
                val role = roles?.get(index)
                val slot = if (spreadNext != null) (if (role == SpreadCurlMeshMapper.Role.BACK) 1 else 0) else turningTexture
                createMesh(batch, frame, slot, logicalWidth, logicalHeight, spreadNext, role)
            }
        }
        val saved = canvas.save()
        try {
            canvas.clipRect(bounds)
            val underlayState = canvas.save()
            canvas.scale(current.width / logicalWidth, current.height / logicalHeight)
            paint.shader = null
            paint.blendMode = BlendMode.SRC
            if (spreadNext != null) {
                val leftPage = if (spreadNext) current else target
                val rightPage = if (spreadNext) target else current
                val halfLogical = logicalWidth * 0.5f
                canvas.drawBitmap(
                    leftPage,
                    Rect(0, 0, leftPage.width / 2, leftPage.height),
                    RectF(0f, 0f, halfLogical, logicalHeight),
                    paint,
                )
                canvas.drawBitmap(
                    rightPage,
                    Rect(rightPage.width / 2, 0, rightPage.width, rightPage.height),
                    RectF(halfLogical, 0f, logicalWidth, logicalHeight),
                    paint,
                )
            } else if (underlays.isEmpty()) {
                canvas.drawBitmap(pages[underTexture], null, RectF(0f, 0f, logicalWidth, logicalHeight), paint)
            } else for ((texture, rect) in underlays) {
                canvas.drawBitmap(pages[texture], null, RectF(rect.x.toFloat(), rect.y.toFloat(),
                    (rect.x + rect.width).toFloat(), (rect.y + rect.height).toFloat()), paint)
            }
            canvas.restoreToCount(underlayState)
            for (index in meshes.indices) {
                val mesh = meshes[index] ?: continue
                val batch = frame.batches[index]
                paint.blendMode = if (batch.blendEnabled) BlendMode.SRC_OVER else BlendMode.SRC
                val role = roles?.get(index)
                val shaderSlot = if (spreadNext != null) {
                    if (role == SpreadCurlMeshMapper.Role.BACK) 1 else 0
                } else turningTexture
                paint.shader = when {
                    batch.mode == 0 -> null
                    spreadNext != null && batch.mode == 12 -> whiteShader
                    else -> shaders[shaderSlot]
                }
                // drawMesh 的 blendMode 参数是网格颜色与 paint（颜色/着色器）之间的 SkBlender，画布合成由 paint.blendMode（SRC_OVER）完成：
                // mode 0（shader=null、paint.color=WHITE）与双页 mode 12（whiteShader）经 MODULATE 都得到预乘 tint；
                // mode 3 经 MODULATE 得到 tint*texture。三者再经 SRC_OVER 合成到画布，与 GLES 的 (ONE, ONE_MINUS_SRC_ALPHA) 完全一致。
                // 单页 mode 12 沿用原 DST_IN 不变。
                val blend = if (spreadNext == null && batch.mode == 12) BlendMode.DST_IN else BlendMode.MODULATE
                canvas.drawMesh(mesh, blend, paint)
            }
        } finally {
            canvas.restoreToCount(saved)
        }
    }

    fun canDraw(width: Double, height: Double, underlays: List<Pair<Int, CurlRect>>,
                opaquePageBackground: Boolean, spreadNext: Boolean? = null): Boolean {
        if (spreadNext != null) return opaquePageBackground && width > 0.0 && height > 0.0
        return opaquePageBackground && (underlays.isEmpty() || underlays.any { (_, rect) ->
            rect.x <= 0.0 && rect.y <= 0.0 && rect.x + rect.width >= width && rect.y + rect.height >= height
        })
    }

    private fun createMesh(
        batch: CurlDrawBatch,
        frame: CurlMeshFrame,
        texture: Int,
        width: Float,
        height: Float,
        spreadNext: Boolean? = null,
        role: SpreadCurlMeshMapper.Role? = null,
    ): Mesh {
        val vertices = ByteBuffer.allocateDirect(batch.vertexCount * 32)
            .order(ByteOrder.nativeOrder()).asFloatBuffer()
        val source = ByteBuffer.wrap(batch.vertices).order(ByteOrder.LITTLE_ENDIAN)
        val uScale = pages[texture].width.toFloat() / frame.width
        val vScale = pages[texture].height.toFloat() / frame.height
        val xToNdc = 2f / width
        val yToNdc = -2f / height
        val halfWidth = current.width * .5f
        val halfHeight = current.height * .5f
        repeat(batch.vertexCount) { vertex ->
            val at = vertex * 64
            // Match the GLES projection and viewport rounding before interpolating on HWUI's pixel grid.
            val rawX = source.getFloat(at)
            val logicalX = if (spreadNext != null) {
                SpreadCurlMeshMapper.mapLogicalX(rawX, width, spreadNext)
            } else rawX
            val x = ((logicalX * xToNdc - 1f) + 1f) * halfWidth
            val y = (1f - (source.getFloat(at + 4) * yToNdc + 1f)) * halfHeight
            val rawU = source.getFloat(at + 16)
            val mappedU = if (spreadNext != null) {
                if (role == SpreadCurlMeshMapper.Role.BACK) {
                    SpreadCurlMeshMapper.mapBackTextureU(rawU, frame.width.toFloat(), spreadNext)
                } else {
                    SpreadCurlMeshMapper.mapFrontTextureU(rawU, frame.width.toFloat(), spreadNext)
                }
            } else rawU
            vertices.put(x).put(y)
                .put(mappedU * uScale).put(source.getFloat(at + 20) * vScale)
            repeat(4) { channel ->
                vertices.put(BinaryMath.halfToFloat(source.getShort(at + 40 + channel * 2).toInt() and 65535))
            }
        }
        vertices.flip()
        val indices = batch.indices ?: return Mesh(specification, Mesh.TRIANGLE_STRIP, vertices,
            batch.count, bounds)
        val elements = ByteBuffer.allocateDirect(batch.count * 2).order(ByteOrder.nativeOrder())
            .asShortBuffer().apply { put(indices, 0, batch.count); flip() }
        return Mesh(specification, Mesh.TRIANGLE_STRIP, vertices, batch.vertexCount, elements, bounds)
    }
}
