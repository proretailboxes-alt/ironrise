package com.example.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

object IronRiseIcons {

    val Crest: ImageVector by lazy {
        ImageVector.Builder(
            name = "IronCrest",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = SolidColor(Color.Black)
            ) {
                moveTo(12f, 2f)
                lineTo(14.2f, 6.2f)
                lineTo(12f, 8.6f)
                lineTo(9.8f, 6.2f)
                close()
                moveTo(4f, 8.5f)
                lineTo(12f, 15.5f)
                lineTo(20f, 8.5f)
                lineTo(20f, 12.2f)
                lineTo(12f, 19.2f)
                lineTo(4f, 12.2f)
                close()
                moveTo(6.5f, 15.8f)
                lineTo(12f, 20.6f)
                lineTo(17.5f, 15.8f)
                lineTo(17.5f, 18.2f)
                lineTo(12f, 22.8f)
                lineTo(6.5f, 18.2f)
                close()
            }
        }.build()
    }

    val Dumbbell: ImageVector by lazy {
        ImageVector.Builder(
            name = "IronDumbbell",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(2f, 9f)
                horizontalLineTo(4.5f)
                verticalLineTo(15f)
                horizontalLineTo(2f)
                close()
                moveTo(5.5f, 6.5f)
                horizontalLineTo(8.5f)
                verticalLineTo(17.5f)
                horizontalLineTo(5.5f)
                close()
                moveTo(9f, 10.7f)
                horizontalLineTo(15f)
                verticalLineTo(13.3f)
                horizontalLineTo(9f)
                close()
                moveTo(15.5f, 6.5f)
                horizontalLineTo(18.5f)
                verticalLineTo(17.5f)
                horizontalLineTo(15.5f)
                close()
                moveTo(19.5f, 9f)
                horizontalLineTo(22f)
                verticalLineTo(15f)
                horizontalLineTo(19.5f)
                close()
            }
        }.build()
    }

    val Bowl: ImageVector by lazy {
        ImageVector.Builder(
            name = "IronBowl",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 4f)
                curveTo(14.5f, 4f, 16.5f, 5.8f, 16.5f, 8.2f)
                curveTo(14.2f, 8.5f, 12.4f, 6.8f, 12f, 4f)
                close()
                moveTo(3f, 11f)
                horizontalLineTo(21f)
                curveTo(21f, 15.8f, 17.5f, 19.5f, 12f, 19.5f)
                curveTo(6.5f, 19.5f, 3f, 15.8f, 3f, 11f)
                close()
                moveTo(7.5f, 20.5f)
                horizontalLineTo(16.5f)
                verticalLineTo(22f)
                horizontalLineTo(7.5f)
                close()
            }
        }.build()
    }

    val ProgressBars: ImageVector by lazy {
        ImageVector.Builder(
            name = "IronProgressBars",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(3f, 14f)
                horizontalLineTo(7f)
                verticalLineTo(21f)
                horizontalLineTo(3f)
                close()
                moveTo(10f, 10f)
                horizontalLineTo(14f)
                verticalLineTo(21f)
                horizontalLineTo(10f)
                close()
                moveTo(17f, 4f)
                horizontalLineTo(21f)
                verticalLineTo(21f)
                horizontalLineTo(17f)
                close()
            }
        }.build()
    }

    val Shield: ImageVector by lazy {
        ImageVector.Builder(
            name = "IronShield",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 2.5f)
                lineTo(20f, 5.8f)
                verticalLineTo(11.8f)
                curveTo(20f, 16.6f, 16.6f, 20.6f, 12f, 22f)
                curveTo(7.4f, 20.6f, 4f, 16.6f, 4f, 11.8f)
                verticalLineTo(5.8f)
                close()
            }
        }.build()
    }

    val BoltSteps: ImageVector by lazy {
        ImageVector.Builder(
            name = "IronBoltSteps",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(13.5f, 2f)
                lineTo(5f, 13f)
                horizontalLineTo(11.5f)
                lineTo(10.5f, 22f)
                lineTo(19f, 11f)
                horizontalLineTo(12.5f)
                close()
            }
        }.build()
    }

    val Droplet: ImageVector by lazy {
        ImageVector.Builder(
            name = "IronDroplet",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 2.5f)
                curveTo(12f, 2.5f, 5.5f, 10.2f, 5.5f, 15f)
                curveTo(5.5f, 18.6f, 8.4f, 21.5f, 12f, 21.5f)
                curveTo(15.6f, 21.5f, 18.5f, 18.6f, 18.5f, 15f)
                curveTo(18.5f, 10.2f, 12f, 2.5f, 12f, 2.5f)
                close()
            }
        }.build()
    }

    val Spark: ImageVector by lazy {
        ImageVector.Builder(
            name = "IronSpark",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 2f)
                lineTo(14.5f, 9.5f)
                lineTo(22f, 12f)
                lineTo(14.5f, 14.5f)
                lineTo(12f, 22f)
                lineTo(9.5f, 14.5f)
                lineTo(2f, 12f)
                lineTo(9.5f, 9.5f)
                close()
            }
        }.build()
    }

    val Flame: ImageVector by lazy {
        ImageVector.Builder(
            name = "IronFlame",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12.8f, 2.2f)
                curveTo(12.8f, 2.2f, 18f, 6.8f, 18f, 13.2f)
                curveTo(18f, 17.5f, 15.2f, 21f, 11.5f, 21f)
                curveTo(8.1f, 21f, 5.8f, 18.4f, 5.8f, 15.2f)
                curveTo(5.8f, 12.1f, 7.7f, 9.5f, 9.2f, 8.2f)
                curveTo(9.2f, 10.2f, 10.4f, 11.2f, 11.2f, 11.5f)
                curveTo(10.6f, 8.3f, 12.8f, 2.2f, 12.8f, 2.2f)
                close()
            }
        }.build()
    }

    val TargetArrow: ImageVector by lazy {
        ImageVector.Builder(
            name = "IronTargetArrow",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 16f)
                lineTo(10f, 10f)
                lineTo(14f, 14f)
                lineTo(20f, 6f)
                moveTo(15f, 6f)
                horizontalLineTo(20f)
                verticalLineTo(11f)
            }
        }.build()
    }

    val Chest: ImageVector by lazy {
        ImageVector.Builder(
            name = "IronChest",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(4f, 9f)
                curveTo(4f, 6.2f, 6.2f, 4f, 9f, 4f)
                horizontalLineTo(15f)
                curveTo(17.8f, 4f, 20f, 6.2f, 20f, 9f)
                verticalLineTo(10.5f)
                horizontalLineTo(4f)
                close()
                moveTo(4f, 12f)
                horizontalLineTo(10.5f)
                verticalLineTo(14.5f)
                horizontalLineTo(13.5f)
                verticalLineTo(12f)
                horizontalLineTo(20f)
                verticalLineTo(18.5f)
                curveTo(20f, 19.6f, 19.1f, 20.5f, 18f, 20.5f)
                horizontalLineTo(6f)
                curveTo(4.9f, 20.5f, 4f, 19.6f, 4f, 18.5f)
                close()
            }
        }.build()
    }

    val Trophy: ImageVector by lazy {
        ImageVector.Builder(
            name = "IronTrophy",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(6f, 3f)
                horizontalLineTo(18f)
                verticalLineTo(8.5f)
                curveTo(18f, 11.8f, 15.3f, 14.5f, 12f, 14.5f)
                curveTo(8.7f, 14.5f, 6f, 11.8f, 6f, 8.5f)
                close()
                moveTo(3f, 4.5f)
                horizontalLineTo(5.2f)
                verticalLineTo(9.2f)
                curveTo(3.8f, 8.8f, 3f, 7.6f, 3f, 6.2f)
                close()
                moveTo(18.8f, 4.5f)
                horizontalLineTo(21f)
                verticalLineTo(6.2f)
                curveTo(21f, 7.6f, 20.2f, 8.8f, 18.8f, 9.2f)
                close()
                moveTo(10.5f, 15f)
                horizontalLineTo(13.5f)
                verticalLineTo(18.5f)
                horizontalLineTo(16.5f)
                verticalLineTo(21f)
                horizontalLineTo(7.5f)
                verticalLineTo(18.5f)
                horizontalLineTo(10.5f)
                close()
            }
        }.build()
    }

    val CoachHex: ImageVector by lazy {
        ImageVector.Builder(
            name = "IronCoachHex",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 2f)
                lineTo(20.5f, 6.8f)
                verticalLineTo(15.2f)
                lineTo(14f, 19f)
                lineTo(10f, 22f)
                lineTo(10.5f, 18.4f)
                lineTo(3.5f, 15.2f)
                verticalLineTo(6.8f)
                close()
            }
        }.build()
    }

    val Bell: ImageVector by lazy {
        ImageVector.Builder(
            name = "IronBell",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 2.5f)
                curveTo(8.5f, 2.5f, 6f, 5.2f, 6f, 8.8f)
                verticalLineTo(14.5f)
                lineTo(4f, 17f)
                horizontalLineTo(20f)
                lineTo(18f, 14.5f)
                verticalLineTo(8.8f)
                curveTo(18f, 5.2f, 15.5f, 2.5f, 12f, 2.5f)
                close()
                moveTo(9.5f, 18.5f)
                horizontalLineTo(14.5f)
                curveTo(14.2f, 20.1f, 13.2f, 21.2f, 12f, 21.2f)
                curveTo(10.8f, 21.2f, 9.8f, 20.1f, 9.5f, 18.5f)
                close()
            }
        }.build()
    }
}
