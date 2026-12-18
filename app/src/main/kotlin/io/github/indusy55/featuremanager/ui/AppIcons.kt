package io.github.indusy55.featuremanager.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/** Outlined rounded house icon matching the Miuix 24dp line-icon style. */
val HomeIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "Home",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.9f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(3.5f, 10.8f)
            lineTo(12f, 3.6f)
            lineTo(20.5f, 10.8f)
            moveTo(5.7f, 9.4f)
            verticalLineTo(19.6f)
            curveTo(5.7f, 20.1f, 6.1f, 20.4f, 6.6f, 20.4f)
            horizontalLineTo(17.4f)
            curveTo(17.9f, 20.4f, 18.3f, 20.1f, 18.3f, 19.6f)
            verticalLineTo(9.4f)
            moveTo(10f, 20.4f)
            verticalLineTo(14.6f)
            horizontalLineTo(14f)
            verticalLineTo(20.4f)
        }
    }.build()
}

/** Outlined four-point capability icon matching the Miuix 24dp line-icon style. */
val FeatureIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "Feature",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.9f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(12f, 3.2f)
            curveTo(12.8f, 8.2f, 15.8f, 11.2f, 20.8f, 12f)
            curveTo(15.8f, 12.8f, 12.8f, 15.8f, 12f, 20.8f)
            curveTo(11.2f, 15.8f, 8.2f, 12.8f, 3.2f, 12f)
            curveTo(8.2f, 11.2f, 11.2f, 8.2f, 12f, 3.2f)
            close()
        }
    }.build()
}
