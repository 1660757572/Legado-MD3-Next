package io.legado.app.constant

import androidx.annotation.IntDef

@Suppress("ConstPropertyName")
object PageAnim {

    const val coverPageAnim = 0

    const val slidePageAnim = 1

    const val simulationPageAnim = 2

    const val scrollPageAnim = 3

    const val fadePageAnim = 4
    const val noAnim = 5
    const val iosCurlPageAnim = 6
    const val googleCurlPageAnim = 7
    const val parallaxPageAnim = 8

    /**
     * 水波纹：以触点/点击位置为圆心，一圈圈波纹把新页推出来
     * （像电子阅读器点一下水面那样：圆心扩散 + 多层同心波前 + 波峰微光）。
     */
    const val waterRipplePageAnim = 9

    @Target(AnnotationTarget.VALUE_PARAMETER)
    @Retention(AnnotationRetention.SOURCE)
    @IntDef(
        coverPageAnim,
        slidePageAnim,
        simulationPageAnim,
        scrollPageAnim,
        fadePageAnim,
        noAnim,
        iosCurlPageAnim,
        googleCurlPageAnim,
        parallaxPageAnim,
        waterRipplePageAnim,
    )
    annotation class Anim

}
