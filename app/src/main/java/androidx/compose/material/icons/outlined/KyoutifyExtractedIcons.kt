package androidx.compose.material.icons.outlined

import androidx.compose.material.icons.Icons
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

private var _libraryMusic: ImageVector? = null

val Icons.Outlined.LibraryMusic: ImageVector
    get() {
        _libraryMusic?.let { return it }
        val built = ImageVector.Builder(
            name = "LibraryMusic",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
            autoMirror = false
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(20.0f, 2f)
                lineTo(8.0f, 2f)
                curveToRelative(-1.1f, 0f, -2.0f, 0.9f, -2.0f, 2f)
                verticalLineToRelative(12.0f)
                curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                horizontalLineToRelative(12.0f)
                curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2.0f)
                lineTo(22.0f, 4.0f)
                curveToRelative(0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                close()
                moveTo(20.0f, 16.0f)
                lineTo(8.0f, 16.0f)
                lineTo(8.0f, 4.0f)
                horizontalLineToRelative(12.0f)
                verticalLineToRelative(12.0f)
                close()
                moveTo(12.5f, 15.0f)
                curveToRelative(1.38f, 0f, 2.5f, -1.12f, 2.5f, -2.5f)
                lineTo(15.0f, 7.0f)
                horizontalLineToRelative(3.0f)
                lineTo(18.0f, 5.0f)
                horizontalLineToRelative(-4.0f)
                verticalLineToRelative(5.51f)
                curveToRelative(-0.42f, -0.32f, -0.93f, -0.51f, -1.5f, -0.51f)
                curveToRelative(-1.38f, 0f, -2.5f, 1.12f, -2.5f, 2.5f)
                reflectiveCurveToRelative(1.12f, 2.5f, 2.5f, 2.5f)
                close()
                moveTo(4.0f, 6.0f)
                lineTo(2f, 6.0f)
                verticalLineToRelative(14.0f)
                curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                horizontalLineToRelative(14.0f)
                verticalLineToRelative(-2.0f)
                lineTo(4.0f, 20.0f)
                lineTo(4.0f, 6.0f)
                close()
            }
        }.build()
        _libraryMusic = built
        return built
    }

private var _tune: ImageVector? = null

val Icons.Outlined.Tune: ImageVector
    get() {
        _tune?.let { return it }
        val built = ImageVector.Builder(
            name = "Tune",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
            autoMirror = false
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(3.0f, 17.0f)
                verticalLineToRelative(2f)
                horizontalLineToRelative(6.0f)
                verticalLineToRelative(-2.0f)
                lineTo(3.0f, 17.0f)
                close()
                moveTo(3.0f, 5.0f)
                verticalLineToRelative(2f)
                horizontalLineToRelative(10.0f)
                lineTo(13.0f, 5.0f)
                lineTo(3.0f, 5.0f)
                close()
                moveTo(13.0f, 21.0f)
                verticalLineToRelative(-2.0f)
                horizontalLineToRelative(8.0f)
                verticalLineToRelative(-2.0f)
                horizontalLineToRelative(-8.0f)
                verticalLineToRelative(-2.0f)
                horizontalLineToRelative(-2.0f)
                verticalLineToRelative(6.0f)
                horizontalLineToRelative(2f)
                close()
                moveTo(7.0f, 9.0f)
                verticalLineToRelative(2f)
                lineTo(3.0f, 11.0f)
                verticalLineToRelative(2f)
                horizontalLineToRelative(4.0f)
                verticalLineToRelative(2f)
                horizontalLineToRelative(2f)
                lineTo(9.0f, 9.0f)
                lineTo(7.0f, 9.0f)
                close()
                moveTo(21.0f, 13.0f)
                verticalLineToRelative(-2.0f)
                lineTo(11.0f, 11.0f)
                verticalLineToRelative(2f)
                horizontalLineToRelative(10.0f)
                close()
                moveTo(15.0f, 9.0f)
                horizontalLineToRelative(2f)
                lineTo(17.0f, 7.0f)
                horizontalLineToRelative(4.0f)
                lineTo(21.0f, 5.0f)
                horizontalLineToRelative(-4.0f)
                lineTo(17.0f, 3.0f)
                horizontalLineToRelative(-2.0f)
                verticalLineToRelative(6.0f)
                close()
            }
        }.build()
        _tune = built
        return built
    }

