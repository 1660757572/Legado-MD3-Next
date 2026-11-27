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

    /** 水波纹：以触点/点击位置为圆心做圆形揭示。 */
    const val waterRipplePageAnim = 9

    /** 海浪：新旧页柔和叠化，用随进度推进的波浪边界揭示目标页。 */
    const val seaWavePageAnim = 10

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
        seaWavePageAnim,
    )
    annotation class Anim

}
