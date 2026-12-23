package com.example.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

object KyoutifyIcons {

    val BookmarkFilled: ImageVector by lazy {
        simpleIcon("BookmarkFilled") {
            moveTo(17f, 3f)
            horizontalLineTo(7f)
            curveTo(5.9f, 3f, 5f, 3.9f, 5f, 5f)
            verticalLineToRelative(16f)
            lineToRelative(7f, -3f)
            lineToRelative(7f, 3f)
            verticalLineTo(5f)
            curveTo(19f, 3.9f, 18.1f, 3f, 17f, 3f)
            close()
        }
    }

    val BookmarkOutline: ImageVector by lazy {
        simpleIcon("BookmarkOutline") {
            moveTo(17f, 3f)
            horizontalLineTo(7f)
            curveTo(5.9f, 3f, 5f, 3.9f, 5f, 5f)
            verticalLineToRelative(16f)
            lineToRelative(7f, -3f)
            lineToRelative(7f, 3f)
            verticalLineTo(5f)
            curveTo(19f, 3.9f, 18.1f, 3f, 17f, 3f)
            close()
            moveTo(17f, 18f)
            lineToRelative(-5f, -2.18f)
            lineTo(7f, 18f)
            verticalLineTo(5f)
            horizontalLineToRelative(10f)
            verticalLineToRelative(13f)
            close()
        }
    }

    val DirectionsCar: ImageVector by lazy {
        simpleIcon("DirectionsCar") {
            moveTo(18.92f, 6.01f)
            curveTo(18.72f, 5.42f, 18.16f, 5f, 17.5f, 5f)
            horizontalLineToRelative(-11f)
            curveTo(5.84f, 5f, 5.29f, 5.42f, 5.08f, 6.01f)
            lineTo(3f, 12f)
            verticalLineToRelative(8f)
            curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
            horizontalLineToRelative(1f)
            curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1f)
            verticalLineToRelative(-1f)
            horizontalLineToRelative(12f)
            verticalLineToRelative(1f)
            curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
            horizontalLineToRelative(1f)
            curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1f)
            verticalLineToRelative(-8f)
            lineToRelative(-2.08f, -5.99f)
            close()
            moveTo(6.5f, 16f)
            curveToRelative(-0.83f, 0f, -1.5f, -0.67f, -1.5f, -1.5f)
            reflectiveCurveTo(5.67f, 13f, 6.5f, 13f)
            reflectiveCurveTo(8f, 13.67f, 8f, 14.5f)
            reflectiveCurveTo(7.33f, 16f, 6.5f, 16f)
            close()
            moveTo(17.5f, 16f)
            curveToRelative(-0.83f, 0f, -1.5f, -0.67f, -1.5f, -1.5f)
            reflectiveCurveToRelative(0.67f, -1.5f, 1.5f, -1.5f)
            reflectiveCurveToRelative(1.5f, 0.67f, 1.5f, 1.5f)
            reflectiveCurveTo(18.33f, 16f, 17.5f, 16f)
            close()
            moveTo(5f, 11f)
            lineToRelative(1.5f, -4.5f)
            horizontalLineToRelative(11f)
            lineTo(19f, 11f)
            horizontalLineTo(5f)
            close()
        }
    }

    val TimerFocus: ImageVector by lazy {
        simpleIcon("TimerFocus") {
            moveTo(15f, 1f)
            horizontalLineTo(9f)
            verticalLineToRelative(2f)
            horizontalLineToRelative(6f)
            verticalLineTo(1f)
            close()
            moveTo(11f, 14f)
            horizontalLineToRelative(2f)
            verticalLineTo(8f)
            horizontalLineToRelative(-2f)
            verticalLineTo(14f)
            close()
            moveTo(19.03f, 7.39f)
            lineToRelative(1.42f, -1.42f)
            curveToRelative(-0.43f, -0.51f, -0.9f, -0.99f, -1.41f, -1.41f)
            lineToRelative(-1.42f, 1.42f)
            curveTo(16.07f, 4.74f, 14.12f, 4f, 12f, 4f)
            curveToRelative(-4.97f, 0f, -9f, 4.03f, -9f, 9f)
            reflectiveCurveToRelative(4.02f, 9f, 9f, 9f)
            reflectiveCurveToRelative(9f, -4.03f, 9f, -9f)
            curveToRelative(0f, -2.12f, -0.74f, -4.07f, -1.97f, -5.61f)
            close()
            moveTo(12f, 20f)
            curveToRelative(-3.87f, 0f, -7f, -3.13f, -7f, -7f)
            reflectiveCurveToRelative(3.13f, -7f, 7f, -7f)
            reflectiveCurveToRelative(7f, 3.13f, 7f, 7f)
            reflectiveCurveTo(15.87f, 20f, 12f, 20f)
            close()
        }
    }

    val ShareCard: ImageVector by lazy {
        simpleIcon("ShareCard") {
            moveTo(18f, 16.08f)
            curveToRelative(-0.76f, 0f, -1.44f, 0.3f, -1.96f, 0.77f)
            lineTo(8.91f, 12.7f)
            curveToRelative(0.05f, -0.23f, 0.09f, -0.46f, 0.09f, -0.7f)
            reflectiveCurveToRelative(-0.04f, -0.47f, -0.09f, -0.7f)
            lineToRelative(7.05f, -4.11f)
            curveToRelative(0.54f, 0.5f, 1.25f, 0.81f, 2.04f, 0.81f)
            curveToRelative(1.66f, 0f, 3f, -1.34f, 3f, -3f)
            reflectiveCurveToRelative(-1.34f, -3f, -3f, -3f)
            reflectiveCurveToRelative(-3f, 1.34f, -3f, 3f)
            curveToRelative(0f, 0.24f, 0.04f, 0.47f, 0.09f, 0.7f)
            lineTo(8.04f, 9.81f)
            curveTo(7.5f, 9.31f, 6.79f, 9f, 6f, 9f)
            curveToRelative(-1.66f, 0f, -3f, 1.34f, -3f, 3f)
            reflectiveCurveToRelative(1.34f, 3f, 3f, 3f)
            curveToRelative(0.79f, 0f, 1.5f, -0.31f, 2.04f, -0.81f)
            lineToRelative(7.12f, 4.16f)
            curveToRelative(-0.05f, 0.21f, -0.08f, 0.43f, -0.08f, 0.65f)
            curveToRelative(0f, 1.61f, 1.31f, 2.92f, 2.92f, 2.92f)
            reflectiveCurveToRelative(2.92f, -1.31f, 2.92f, -2.92f)
            reflectiveCurveToRelative(-1.31f, -2.92f, -2.92f, -2.92f)
            close()
        }
    }

    val TranslateDual: ImageVector by lazy {
        simpleIcon("TranslateDual") {
            moveTo(12.87f, 15.07f)
            lineToRelative(-2.54f, -2.51f)
            lineToRelative(0.03f, -0.03f)
            curveToRelative(1.74f, -1.94f, 2.98f, -4.17f, 3.71f, -6.53f)
            horizontalLineTo(17f)
            verticalLineTo(4f)
            horizontalLineToRelative(-7f)
            verticalLineTo(2f)
            horizontalLineTo(8f)
            verticalLineToRelative(2f)
            horizontalLineTo(1f)
            verticalLineToRelative(1.99f)
            horizontalLineToRelative(11.17f)
            curveTo(11.5f, 7.92f, 10.44f, 9.75f, 9f, 11.35f)
            curveTo(8.07f, 10.32f, 7.3f, 9.19f, 6.69f, 8f)
            horizontalLineToRelative(-2f)
            curveToRelative(0.73f, 1.63f, 1.73f, 3.17f, 2.98f, 4.56f)
            lineToRelative(-5.09f, 5.02f)
            lineTo(4f, 19f)
            lineToRelative(5f, -5f)
            lineToRelative(3.11f, 3.11f)
            lineToRelative(0.76f, -2.04f)
            close()
            moveTo(18.5f, 10f)
            horizontalLineToRelative(-2f)
            lineTo(12f, 22f)
            horizontalLineToRelative(2f)
            lineToRelative(1.12f, -3f)
            horizontalLineToRelative(4.75f)
            lineTo(21f, 22f)
            horizontalLineToRelative(2f)
            lineToRelative(-4.5f, -12f)
            close()
            moveTo(15.88f, 17f)
            lineToRelative(1.62f, -4.33f)
            lineTo(19.12f, 17f)
            horizontalLineToRelative(-3.24f)
            close()
        }
    }

    val DragHandle: ImageVector by lazy {
        simpleIcon("DragHandle") {
            moveTo(20f, 9f)
            horizontalLineTo(4f)
            verticalLineToRelative(2f)
            horizontalLineToRelative(16f)
            verticalLineTo(9f)
            close()
            moveTo(4f, 15f)
            horizontalLineToRelative(16f)
            verticalLineToRelative(-2f)
            horizontalLineTo(4f)
            verticalLineToRelative(2f)
            close()
        }
    }

    val Home: ImageVector by lazy {
        simpleIcon("Home") {
            moveTo(12f, 3f)
            lineTo(2f, 11f)
            horizontalLineTo(4f)
            verticalLineTo(21f)
            horizontalLineTo(9f)
            verticalLineTo(15f)
            horizontalLineTo(15f)
            verticalLineTo(21f)
            horizontalLineTo(20f)
            verticalLineTo(11f)
            horizontalLineTo(22f)
            close()
        }
    }

    val CloudFetch: ImageVector by lazy {
        simpleIcon("CloudFetch") {
            moveTo(19.35f, 10.04f)
            curveTo(18.67f, 6.59f, 15.64f, 4f, 12f, 4f)
            curveTo(9.11f, 4f, 6.6f, 5.64f, 5.35f, 8.04f)
            curveTo(2.34f, 8.36f, 0f, 10.91f, 0f, 14f)
            curveToRelative(0f, 3.31f, 2.69f, 6f, 6f, 6f)
            horizontalLineToRelative(13f)
            curveToRelative(2.76f, 0f, 5f, -2.24f, 5f, -5f)
            curveToRelative(0f, -2.64f, -2.05f, -4.78f, -4.65f, -4.96f)
            close()
            moveTo(17f, 13f)
            lineToRelative(-5f, 5f)
            lineToRelative(-5f, -5f)
            horizontalLineToRelative(3f)
            verticalLineTo(9f)
            horizontalLineToRelative(4f)
            verticalLineToRelative(4f)
            horizontalLineToRelative(3f)
            close()
        }
    }

    val HealthScan: ImageVector by lazy {
        simpleIcon("HealthScan") {
            moveTo(19.36f, 10.04f)
            curveTo(18.67f, 6.59f, 15.64f, 4f, 12f, 4f)
            curveTo(8.36f, 4f, 5.33f, 6.59f, 4.64f, 10.04f)
            lineTo(3f, 12f)
            lineToRelative(1.64f, 1.96f)
            curveTo(5.33f, 17.41f, 8.36f, 20f, 12f, 20f)
            curveToRelative(3.64f, 0f, 6.67f, -2.59f, 7.36f, -6.04f)
            lineTo(21f, 12f)
            lineToRelative(-1.64f, -1.96f)
            close()
            moveTo(10.5f, 16f)
            lineToRelative(-3.5f, -3.5f)
            lineToRelative(1.41f, -1.41f)
            lineTo(10.5f, 13.17f)
            lineToRelative(5.09f, -5.09f)
            lineTo(17f, 9.5f)
            lineTo(10.5f, 16f)
            close()
        }
    }

    val FolderOff: ImageVector by lazy {
        simpleIcon("FolderOff") {
            moveTo(20f, 6f)
            horizontalLineToRelative(-8f)
            lineToRelative(-2f, -2f)
            horizontalLineTo(7.17f)
            lineTo(20f, 16.83f)
            verticalLineTo(6f)
            close()
            moveTo(2.1f, 2.1f)
            lineTo(0.69f, 3.51f)
            lineTo(3f, 5.83f)
            verticalLineTo(18f)
            curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
            horizontalLineToRelative(12.17f)
            lineToRelative(2.31f, 2.31f)
            lineToRelative(1.41f, -1.41f)
            lineTo(2.1f, 2.1f)
            close()
        }
    }

    val TagMood: ImageVector by lazy {
        simpleIcon("TagMood") {
            moveTo(21.41f, 11.58f)
            lineToRelative(-9f, -9f)
            curveTo(12.05f, 2.22f, 11.55f, 2f, 11f, 2f)
            horizontalLineTo(4f)
            curveTo(2.9f, 2f, 2f, 2.9f, 2f, 4f)
            verticalLineToRelative(7f)
            curveToRelative(0f, 0.55f, 0.22f, 1.05f, 0.59f, 1.42f)
            lineToRelative(9f, 9f)
            curveToRelative(0.36f, 0.36f, 0.86f, 0.58f, 1.41f, 0.58f)
            curveToRelative(0.55f, 0f, 1.05f, -0.22f, 1.41f, -0.59f)
            lineToRelative(7f, -7f)
            curveToRelative(0.37f, -0.36f, 0.59f, -0.86f, 0.59f, -1.41f)
            curveToRelative(0f, -0.55f, -0.23f, -1.06f, -0.59f, -1.42f)
            close()
            moveTo(5.5f, 7f)
            curveTo(4.67f, 7f, 4f, 6.33f, 4f, 5.5f)
            reflectiveCurveTo(4.67f, 4f, 5.5f, 4f)
            reflectiveCurveTo(7f, 4.67f, 7f, 5.5f)
            reflectiveCurveTo(6.33f, 7f, 5.5f, 7f)
            close()
        }
    }

    val DimmerMoon: ImageVector by lazy {
        simpleIcon("DimmerMoon") {
            moveTo(20f, 15.31f)
            lineTo(23.31f, 12f)
            lineTo(20f, 8.69f)
            verticalLineTo(4f)
            horizontalLineToRelative(-4.69f)
            lineTo(12f, 0.69f)
            lineTo(8.69f, 4f)
            horizontalLineTo(4f)
            verticalLineToRelative(4.69f)
            lineTo(0.69f, 12f)
            lineTo(4f, 15.31f)
            verticalLineTo(20f)
            horizontalLineToRelative(4.69f)
            lineTo(12f, 23.31f)
            lineTo(15.31f, 20f)
            horizontalLineTo(20f)
            verticalLineToRelative(-4.69f)
            close()
            moveTo(12f, 18f)
            curveToRelative(-3.31f, 0f, -6f, -2.69f, -6f, -6f)
            reflectiveCurveToRelative(2.69f, -6f, 6f, -6f)
            reflectiveCurveToRelative(6f, 2.69f, 6f, 6f)
            reflectiveCurveToRelative(-2.69f, 6f, -6f, 6f)
            close()
        }
    }

    val RadioWave: ImageVector by lazy {
        simpleIcon("RadioWave") {
            moveTo(3.24f, 6.15f)
            curveTo(2.51f, 6.43f, 2f, 7.17f, 2f, 8f)
            verticalLineToRelative(12f)
            curveToRelative(0f, 1.1f, 0.89f, 2f, 2f, 2f)
            horizontalLineToRelative(16f)
            curveToRelative(1.11f, 0f, 2f, -0.9f, 2f, -2f)
            verticalLineTo(8f)
            curveToRelative(0f, -1.11f, -0.89f, -2f, -2f, -2f)
            horizontalLineTo(8.3f)
            lineToRelative(8.26f, -3.34f)
            lineTo(15.88f, 1f)
            lineTo(3.24f, 6.15f)
            close()
            moveTo(7f, 20f)
            curveToRelative(-1.66f, 0f, -3f, -1.34f, -3f, -3f)
            reflectiveCurveToRelative(1.34f, -3f, 3f, -3f)
            reflectiveCurveToRelative(3f, 1.34f, 3f, 3f)
            reflectiveCurveToRelative(-1.34f, 3f, -3f, 3f)
            close()
            moveTo(20f, 12f)
            horizontalLineToRelative(-2f)
            verticalLineToRelative(-2f)
            horizontalLineToRelative(-2f)
            verticalLineToRelative(2f)
            horizontalLineTo(4f)
            verticalLineTo(8f)
            horizontalLineToRelative(16f)
            verticalLineToRelative(4f)
            close()
        }
    }

    val KaraokeMic: ImageVector by lazy {
        simpleIcon("KaraokeMic") {
            moveTo(12f, 14f)
            curveToRelative(1.66f, 0f, 3f, -1.34f, 3f, -3f)
            verticalLineTo(5f)
            curveToRelative(0f, -1.66f, -1.34f, -3f, -3f, -3f)
            reflectiveCurveTo(9f, 3.34f, 9f, 5f)
            verticalLineToRelative(6f)
            curveToRelative(0f, 1.66f, 1.34f, 3f, 3f, 3f)
            close()
            moveTo(17.91f, 11f)
            curveToRelative(-0.49f, 0f, -0.9f, 0.36f, -0.98f, 0.85f)
            curveTo(16.52f, 14.2f, 14.47f, 16f, 12f, 16f)
            reflectiveCurveToRelative(-4.52f, -1.8f, -4.93f, -4.15f)
            curveToRelative(-0.08f, -0.49f, -0.49f, -0.85f, -0.98f, -0.85f)
            curveToRelative(-0.61f, 0f, -1.09f, 0.54f, -1f, 1.14f)
            curveToRelative(0.49f, 3f, 2.89f, 5.35f, 5.91f, 5.78f)
            verticalLineTo(20f)
            curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
            reflectiveCurveToRelative(1f, -0.45f, 1f, -1f)
            verticalLineToRelative(-2.08f)
            curveToRelative(3.02f, -0.43f, 5.42f, -2.78f, 5.91f, -5.78f)
            curveToRelative(0.1f, -0.6f, -0.39f, -1.14f, -1f, -1.14f)
            close()
        }
    }

    val SpatialWave: ImageVector by lazy {
        simpleIcon("SpatialWave") {
            moveTo(12f, 3f)
            curveTo(7.03f, 3f, 3f, 7.03f, 3f, 12f)
            verticalLineToRelative(7f)
            curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
            horizontalLineToRelative(3f)
            verticalLineToRelative(-8f)
            horizontalLineTo(5f)
            verticalLineToRelative(-1f)
            curveToRelative(0f, -3.87f, 3.13f, -7f, 7f, -7f)
            reflectiveCurveToRelative(7f, 3.13f, 7f, 7f)
            verticalLineToRelative(1f)
            horizontalLineToRelative(-3f)
            verticalLineToRelative(8f)
            horizontalLineToRelative(3f)
            curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f)
            verticalLineToRelative(-7f)
            curveToRelative(0f, -4.97f, -4.03f, -9f, -9f, -9f)
            close()
        }
    }

    val VinylLab: ImageVector by lazy {
        simpleIcon("VinylLab") {
            moveTo(12f, 2f)
            curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f)
            reflectiveCurveToRelative(4.48f, 10f, 10f, 10f)
            reflectiveCurveToRelative(10f, -4.48f, 10f, -10f)
            reflectiveCurveTo(17.52f, 2f, 12f, 2f)
            close()
            moveTo(12f, 16.5f)
            curveToRelative(-2.49f, 0f, -4.5f, -2.01f, -4.5f, -4.5f)
            reflectiveCurveTo(9.51f, 7.5f, 12f, 7.5f)
            reflectiveCurveToRelative(4.5f, 2.01f, 4.5f, 4.5f)
            reflectiveCurveToRelative(-2.01f, 4.5f, -4.5f, 4.5f)
            close()
            moveTo(12f, 10.5f)
            curveToRelative(-0.83f, 0f, -1.5f, 0.67f, -1.5f, 1.5f)
            reflectiveCurveToRelative(0.67f, 1.5f, 1.5f, 1.5f)
            reflectiveCurveToRelative(1.5f, -0.67f, 1.5f, -1.5f)
            reflectiveCurveToRelative(-0.67f, -1.5f, -1.5f, -1.5f)
            close()
        }
    }

    val BlendOrbit: ImageVector by lazy {
        simpleIcon("BlendOrbit") {
            moveTo(9f, 6f)
            curveToRelative(-3.31f, 0f, -6f, 2.69f, -6f, 6f)
            reflectiveCurveToRelative(2.69f, 6f, 6f, 6f)
            curveToRelative(1.13f, 0f, 2.18f, -0.32f, 3.08f, -0.87f)
            curveToRelative(-0.69f, -0.96f, -1.08f, -2.14f, -1.08f, -3.41f)
            curveToRelative(0f, -0.58f, 0.08f, -1.14f, 0.24f, -1.68f)
            curveTo(10.67f, 11.41f, 10.17f, 10.75f, 9f, 10.75f)
            curveToRelative(-1.24f, 0f, -2.25f, 1.01f, -2.25f, 2.25f)
            reflectiveCurveTo(7.76f, 15.25f, 9f, 15.25f)
            close()
            moveTo(15f, 6f)
            curveToRelative(-3.31f, 0f, -6f, 2.69f, -6f, 6f)
            reflectiveCurveToRelative(2.69f, 6f, 6f, 6f)
            reflectiveCurveToRelative(6f, -2.69f, 6f, -6f)
            reflectiveCurveToRelative(-2.69f, -6f, -6f, -6f)
            close()
            moveTo(15f, 15.25f)
            curveToRelative(-1.79f, 0f, -3.25f, -1.46f, -3.25f, -3.25f)
            reflectiveCurveToRelative(1.46f, -3.25f, 3.25f, -3.25f)
            reflectiveCurveToRelative(3.25f, 1.46f, 3.25f, 3.25f)
            reflectiveCurveToRelative(-1.46f, 3.25f, -3.25f, 3.25f)
            close()
        }
    }

    val SystemUpdate: ImageVector by lazy {
        simpleIcon("SystemUpdate") {
            moveTo(17f, 1.01f)
            lineTo(7f, 1f)
            curveTo(5.9f, 1f, 5f, 1.9f, 5f, 3f)
            verticalLineToRelative(18f)
            curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
            horizontalLineToRelative(10f)
            curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2f)
            verticalLineTo(3f)
            curveToRelative(0f, -1.1f, -0.9f, -1.99f, -2f, -1.99f)
            close()
            moveTo(17f, 19f)
            horizontalLineTo(7f)
            verticalLineTo(5f)
            horizontalLineToRelative(10f)
            verticalLineToRelative(14f)
            close()
            moveTo(16f, 13f)
            horizontalLineToRelative(-3f)
            verticalLineTo(8f)
            horizontalLineToRelative(-2f)
            verticalLineToRelative(5f)
            horizontalLineTo(8f)
            lineToRelative(4f, 4f)
            lineToRelative(4f, -4f)
            close()
        }
    }

    val ThumbDown: ImageVector by lazy {
        simpleIcon("ThumbDown") {
            moveTo(15f, 3f)
            horizontalLineTo(6f)
            curveTo(5.17f, 3f, 4.46f, 3.5f, 4.16f, 4.22f)
            lineTo(1.14f, 11.27f)
            curveTo(1.05f, 11.5f, 1f, 11.74f, 1f, 12f)
            verticalLineToRelative(2f)
            curveTo(1f, 13.1f, 1.9f, 14f, 3f, 14f)
            horizontalLineToRelative(6.31f)
            lineToRelative(-0.95f, 4.57f)
            lineToRelative(-0.03f, 0.32f)
            curveTo(5.33f, 19.3f, 5.5f, 19.68f, 5.77f, 19.95f)
            lineTo(6.83f, 21f)
            lineToRelative(6.59f, -6.59f)
            curveTo(13.78f, 14.05f, 14f, 13.55f, 14f, 13f)
            verticalLineTo(5f)
            curveTo(14f, 3.9f, 13.1f, 3f, 12f, 3f)
            close()
            moveTo(16f, 3f)
            verticalLineToRelative(12f)
            horizontalLineToRelative(4f)
            verticalLineTo(3f)
            horizontalLineTo(16f)
            close()
        }
    }

    val ThumbUp: ImageVector by lazy {
        simpleIcon("ThumbUp") {
            moveTo(1f, 21f)
            horizontalLineToRelative(4f)
            verticalLineTo(9f)
            horizontalLineTo(1f)
            verticalLineToRelative(12f)
            close()
            moveTo(23f, 10f)
            curveTo(23f, 8.9f, 22.1f, 8f, 21f, 8f)
            horizontalLineToRelative(-6.31f)
            lineToRelative(0.95f, -4.57f)
            lineToRelative(0.03f, -0.32f)
            curveTo(15.67f, 2.7f, 15.5f, 2.32f, 15.23f, 2.05f)
            lineTo(14.17f, 1f)
            lineTo(7.59f, 7.59f)
            curveTo(7.22f, 7.95f, 7f, 8.45f, 7f, 9f)
            verticalLineToRelative(10f)
            curveTo(7f, 20.1f, 7.9f, 21f, 9f, 21f)
            horizontalLineToRelative(9f)
            curveTo(9.83f, 21f, 10.54f, 20.5f, 10.84f, 19.78f)
            lineToRelative(3.02f, -7.05f)
            curveTo(13.95f, 12.5f, 14f, 12.26f, 14f, 12f)
            verticalLineToRelative(-2f)
            horizontalLineTo(23f)
            close()
        }
    }

    private fun simpleIcon(
        name: String,
        block: androidx.compose.ui.graphics.vector.PathBuilder.() -> Unit
    ): ImageVector {
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.Black), pathBuilder = block)
        }.build()
    }
}
