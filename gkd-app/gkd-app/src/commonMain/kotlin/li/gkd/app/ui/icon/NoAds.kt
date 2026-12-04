package li.gkd.app.ui.icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/** 禁止广告：圈 + AD + 斜杠，和下拉快捷开关用的是同一枚图形。 */
val NoAds: ImageVector
    get() {
        if (_noAds != null) return _noAds!!
        _noAds =
            ImageVector.Builder(
                    name = "NoAds",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 1024f,
                    viewportHeight = 1024f,
                )
                .apply {
                    addPath(
                        pathData =
                            PathParser()
                                .parsePathString(
                                    "M512,996.35c-268.8,0 -486.4,-217.6 -486.4,-486.4s217.6,-486.4 486.4,-486.4 486.4,217.6 486.4,486.4 -217.6,486.4 -486.4,486.4zM936.96,509.95c0,-234.5 -190.46,-424.96 -424.96,-424.96s-424.96,190.46 -424.96,424.96 190.46,424.96 424.96,424.96 424.96,-190.46 424.96,-424.96z",
                                )
                                .toNodes(),
                        fill = SolidColor(Color.Black),
                    )
                    addPath(
                        pathData =
                            PathParser()
                                .parsePathString("M302.08,534.02h100.86l20.99,57.34H287.23z")
                                .toNodes(),
                        fill = SolidColor(Color.Black),
                    )
                    addPath(
                        pathData =
                            PathParser()
                                .parsePathString(
                                    "M326.66,341.5h44.03l138.24,353.79H455.68l-104.45,-267.26L246.27,701.44h-61.44zM546.82,341.5h125.95s158.72,-1.02 158.72,178.18c0,191.49 -180.74,175.62 -180.74,175.62h-103.94V341.5zM604.16,644.61h48.64s120.83,14.34 120.83,-123.39c0,-150.02 -119.3,-128.51 -119.3,-128.51H604.16v251.9z",
                                )
                                .toNodes(),
                        fill = SolidColor(Color.Black),
                    )
                    addPath(
                        pathData =
                            PathParser()
                                .parsePathString(
                                    "M546.82,422.91l-89.6,138.24 24.06,65.02 65.54,-100.35zM718.34,138.75l-128,202.75h69.12L768,170.5c-15.87,-12.8 -34.3,-23.55 -49.66,-31.74zM314.37,890.37l134.66,-211.97 -24.58,-62.98 -157.18,244.22c12.8,10.24 29.18,22.02 47.1,30.72z",
                                )
                                .toNodes(),
                        fill = SolidColor(Color.Black),
                    )
                }
                .build()
        return _noAds!!
    }

private var _noAds: ImageVector? = null
