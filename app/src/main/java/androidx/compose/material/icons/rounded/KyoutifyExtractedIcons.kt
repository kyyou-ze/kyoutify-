package androidx.compose.material.icons.rounded

import androidx.compose.material.icons.Icons
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

private var _album: ImageVector? = null

val Icons.Rounded.Album: ImageVector
    get() {
        _album?.let { return it }
        val built = ImageVector.Builder(
            name = "Album",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
            autoMirror = false
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12.0f, 2f)
                curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12.0f)
                reflectiveCurveToRelative(4.48f, 10.0f, 10.0f, 10.0f)
                reflectiveCurveToRelative(10.0f, -4.48f, 10.0f, -10.0f)
                reflectiveCurveTo(17.52f, 2f, 12.0f, 2f)
                close()
                moveTo(12.0f, 16.5f)
                curveToRelative(-2.49f, 0f, -4.5f, -2.01f, -4.5f, -4.5f)
                reflectiveCurveTo(9.51f, 7.5f, 12.0f, 7.5f)
                reflectiveCurveToRelative(4.5f, 2.01f, 4.5f, 4.5f)
                reflectiveCurveToRelative(-2.01f, 4.5f, -4.5f, 4.5f)
                close()
                moveTo(12.0f, 11.0f)
                curveToRelative(-0.55f, 0f, -1.0f, 0.45f, -1.0f, 1f)
                reflectiveCurveToRelative(0.45f, 1f, 1f, 1f)
                reflectiveCurveToRelative(1f, -0.45f, 1f, -1.0f)
                reflectiveCurveToRelative(-0.45f, -1.0f, -1.0f, -1.0f)
                close()
            }
        }.build()
        _album = built
        return built
    }

private var _arrowDownward: ImageVector? = null

val Icons.Rounded.ArrowDownward: ImageVector
    get() {
        _arrowDownward?.let { return it }
        val built = ImageVector.Builder(
            name = "ArrowDownward",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
            autoMirror = false
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(11.0f, 5.0f)
                verticalLineToRelative(11.17f)
                lineToRelative(-4.88f, -4.88f)
                curveToRelative(-0.39f, -0.39f, -1.03f, -0.39f, -1.42f, 0f)
                curveToRelative(-0.39f, 0.39f, -0.39f, 1.02f, 0f, 1.41f)
                lineToRelative(6.59f, 6.59f)
                curveToRelative(0.39f, 0.39f, 1.02f, 0.39f, 1.41f, 0f)
                lineToRelative(6.59f, -6.59f)
                curveToRelative(0.39f, -0.39f, 0.39f, -1.02f, 0f, -1.41f)
                curveToRelative(-0.39f, -0.39f, -1.02f, -0.39f, -1.41f, 0f)
                lineTo(13.0f, 16.17f)
                verticalLineTo(5.0f)
                curveToRelative(0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
                reflectiveCurveToRelative(-1.0f, 0.45f, -1.0f, 1f)
                close()
            }
        }.build()
        _arrowDownward = built
        return built
    }

private var _arrowUpward: ImageVector? = null

val Icons.Rounded.ArrowUpward: ImageVector
    get() {
        _arrowUpward?.let { return it }
        val built = ImageVector.Builder(
            name = "ArrowUpward",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
            autoMirror = false
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(13.0f, 19.0f)
                verticalLineTo(7.83f)
                lineToRelative(4.88f, 4.88f)
                curveToRelative(0.39f, 0.39f, 1.03f, 0.39f, 1.42f, 0f)
                curveToRelative(0.39f, -0.39f, 0.39f, -1.02f, 0f, -1.41f)
                lineToRelative(-6.59f, -6.59f)
                curveToRelative(-0.39f, -0.39f, -1.02f, -0.39f, -1.41f, 0f)
                lineToRelative(-6.6f, 6.58f)
                curveToRelative(-0.39f, 0.39f, -0.39f, 1.02f, 0f, 1.41f)
                curveToRelative(0.39f, 0.39f, 1.02f, 0.39f, 1.41f, 0f)
                lineTo(11.0f, 7.83f)
                verticalLineTo(19.0f)
                curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
                reflectiveCurveToRelative(1f, -0.45f, 1f, -1.0f)
                close()
            }
        }.build()
        _arrowUpward = built
        return built
    }

private var _audioFile: ImageVector? = null

val Icons.Rounded.AudioFile: ImageVector
    get() {
        _audioFile?.let { return it }
        val built = ImageVector.Builder(
            name = "AudioFile",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
            autoMirror = false
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(19.41f, 7.41f)
                lineToRelative(-4.83f, -4.83f)
                curveTo(14.21f, 2.21f, 13.7f, 2f, 13.17f, 2f)
                horizontalLineTo(6.0f)
                curveTo(4.9f, 2f, 4.01f, 2.9f, 4.01f, 4.0f)
                lineTo(4.0f, 20.0f)
                curveToRelative(0f, 1.1f, 0.89f, 2f, 1.99f, 2f)
                horizontalLineTo(18.0f)
                curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2.0f)
                verticalLineTo(8.83f)
                curveTo(20.0f, 8.3f, 19.79f, 7.79f, 19.41f, 7.41f)
                close()
                moveTo(15.0f, 13.0f)
                horizontalLineToRelative(-2.0f)
                verticalLineToRelative(3.61f)
                curveToRelative(0f, 1.28f, -1.0f, 2.41f, -2.28f, 2.39f)
                curveToRelative(-1.44f, -0.02f, -2.56f, -1.39f, -2.13f, -2.91f)
                curveToRelative(0.21f, -0.72f, 0.8f, -1.31f, 1.53f, -1.51f)
                curveToRelative(0.7f, -0.19f, 1.36f, -0.05f, 1.88f, 0.29f)
                verticalLineTo(12.0f)
                curveToRelative(0f, -0.55f, 0.45f, -1.0f, 1f, -1.0f)
                horizontalLineToRelative(2f)
                curveToRelative(0.55f, 0f, 1f, 0.45f, 1f, 1f)
                curveTo(16.0f, 12.55f, 15.55f, 13.0f, 15.0f, 13.0f)
                close()
                moveTo(14.0f, 9.0f)
                curveToRelative(-0.55f, 0f, -1.0f, -0.45f, -1.0f, -1.0f)
                verticalLineTo(3.5f)
                lineTo(18.5f, 9.0f)
                horizontalLineTo(14.0f)
                close()
            }
        }.build()
        _audioFile = built
        return built
    }

private var _autoAwesome: ImageVector? = null

val Icons.Rounded.AutoAwesome: ImageVector
    get() {
        _autoAwesome?.let { return it }
        val built = ImageVector.Builder(
            name = "AutoAwesome",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
            autoMirror = false
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(19.46f, 8.0f)
                lineToRelative(0.79f, -1.75f)
                lineTo(22.0f, 5.46f)
                curveToRelative(0.39f, -0.18f, 0.39f, -0.73f, 0f, -0.91f)
                lineToRelative(-1.75f, -0.79f)
                lineTo(19.46f, 2f)
                curveToRelative(-0.18f, -0.39f, -0.73f, -0.39f, -0.91f, 0f)
                lineToRelative(-0.79f, 1.75f)
                lineTo(16.0f, 4.54f)
                curveToRelative(-0.39f, 0.18f, -0.39f, 0.73f, 0f, 0.91f)
                lineToRelative(1.75f, 0.79f)
                lineTo(18.54f, 8.0f)
                curveTo(18.72f, 8.39f, 19.28f, 8.39f, 19.46f, 8.0f)
                close()
                moveTo(11.5f, 9.5f)
                lineTo(9.91f, 6.0f)
                curveTo(9.56f, 5.22f, 8.44f, 5.22f, 8.09f, 6.0f)
                lineTo(6.5f, 9.5f)
                lineTo(3.0f, 11.09f)
                curveToRelative(-0.78f, 0.36f, -0.78f, 1.47f, 0f, 1.82f)
                lineToRelative(3.5f, 1.59f)
                lineTo(8.09f, 18.0f)
                curveToRelative(0.36f, 0.78f, 1.47f, 0.78f, 1.82f, 0f)
                lineToRelative(1.59f, -3.5f)
                lineToRelative(3.5f, -1.59f)
                curveToRelative(0.78f, -0.36f, 0.78f, -1.47f, 0f, -1.82f)
                lineTo(11.5f, 9.5f)
                close()
                moveTo(18.54f, 16.0f)
                lineToRelative(-0.79f, 1.75f)
                lineTo(16.0f, 18.54f)
                curveToRelative(-0.39f, 0.18f, -0.39f, 0.73f, 0f, 0.91f)
                lineToRelative(1.75f, 0.79f)
                lineTo(18.54f, 22.0f)
                curveToRelative(0.18f, 0.39f, 0.73f, 0.39f, 0.91f, 0f)
                lineToRelative(0.79f, -1.75f)
                lineTo(22.0f, 19.46f)
                curveToRelative(0.39f, -0.18f, 0.39f, -0.73f, 0f, -0.91f)
                lineToRelative(-1.75f, -0.79f)
                lineTo(19.46f, 16.0f)
                curveTo(19.28f, 15.61f, 18.72f, 15.61f, 18.54f, 16.0f)
                close()
            }
        }.build()
        _autoAwesome = built
        return built
    }

private var _backup: ImageVector? = null

val Icons.Rounded.Backup: ImageVector
    get() {
        _backup?.let { return it }
        val built = ImageVector.Builder(
            name = "Backup",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
            autoMirror = false
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(19.0f, 11.0f)
                curveToRelative(0f, -3.87f, -3.13f, -7.0f, -7.0f, -7.0f)
                curveTo(8.78f, 4.0f, 6.07f, 6.18f, 5.26f, 9.15f)
                curveTo(2.82f, 9.71f, 1f, 11.89f, 1f, 14.5f)
                curveTo(1f, 17.54f, 3.46f, 20.0f, 6.5f, 20.0f)
                curveToRelative(1.76f, 0f, 10.25f, 0f, 12.0f, 0f)
                lineToRelative(0f, 0f)
                curveToRelative(2.49f, -0.01f, 4.5f, -2.03f, 4.5f, -4.52f)
                curveTo(23.0f, 13.15f, 21.25f, 11.26f, 19.0f, 11.0f)
                close()
                moveTo(13.0f, 13.0f)
                verticalLineToRelative(2f)
                curveToRelative(0f, 0.55f, -0.45f, 1f, -1.0f, 1f)
                horizontalLineToRelative(0f)
                curveToRelative(-0.55f, 0f, -1.0f, -0.45f, -1.0f, -1.0f)
                verticalLineToRelative(-2.0f)
                horizontalLineTo(9.21f)
                curveToRelative(-0.45f, 0f, -0.67f, -0.54f, -0.35f, -0.85f)
                lineToRelative(2.79f, -2.79f)
                curveToRelative(0.2f, -0.2f, 0.51f, -0.2f, 0.71f, 0f)
                lineToRelative(2.79f, 2.79f)
                curveToRelative(0.31f, 0.31f, 0.09f, 0.85f, -0.35f, 0.85f)
                horizontalLineTo(13.0f)
                close()
            }
        }.build()
        _backup = built
        return built
    }

private var _balance: ImageVector? = null

val Icons.Rounded.Balance: ImageVector
    get() {
        _balance?.let { return it }
        val built = ImageVector.Builder(
            name = "Balance",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
            autoMirror = false
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(13.0f, 19.0f)
                verticalLineTo(7.83f)
                curveToRelative(0.85f, -0.3f, 1.53f, -0.98f, 1.83f, -1.83f)
                horizontalLineTo(18.0f)
                lineToRelative(-2.78f, 6.49f)
                curveToRelative(-0.17f, 0.39f, -0.23f, 0.84f, -0.11f, 1.25f)
                curveToRelative(0.39f, 1.3f, 1.76f, 2.26f, 3.39f, 2.26f)
                reflectiveCurveToRelative(3.01f, -0.96f, 3.39f, -2.26f)
                curveToRelative(0.12f, -0.41f, 0.06f, -0.86f, -0.11f, -1.25f)
                lineTo(19.0f, 6.0f)
                horizontalLineToRelative(1f)
                curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1.0f)
                reflectiveCurveToRelative(-0.45f, -1.0f, -1.0f, -1.0f)
                horizontalLineToRelative(-5.17f)
                curveTo(14.42f, 2.83f, 13.31f, 2f, 12.0f, 2f)
                reflectiveCurveTo(9.58f, 2.83f, 9.17f, 4.0f)
                lineTo(4.0f, 4.0f)
                curveTo(3.45f, 4.0f, 3.0f, 4.45f, 3.0f, 5.0f)
                curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
                horizontalLineToRelative(1f)
                lineToRelative(-2.78f, 6.49f)
                curveToRelative(-0.17f, 0.39f, -0.23f, 0.84f, -0.11f, 1.25f)
                curveTo(2.49f, 15.04f, 3.87f, 16.0f, 5.5f, 16.0f)
                reflectiveCurveToRelative(3.01f, -0.96f, 3.39f, -2.26f)
                curveToRelative(0.12f, -0.41f, 0.06f, -0.86f, -0.11f, -1.25f)
                lineTo(6.0f, 6.0f)
                horizontalLineToRelative(3.17f)
                curveToRelative(0.3f, 0.85f, 0.98f, 1.53f, 1.83f, 1.83f)
                verticalLineTo(19.0f)
                moveTo(11.0f, 19.0f)
                horizontalLineTo(3.0f)
                curveToRelative(-0.55f, 0f, -1.0f, 0.45f, -1.0f, 1f)
                reflectiveCurveToRelative(0.45f, 1f, 1f, 1f)
                horizontalLineToRelative(18.0f)
                curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1.0f)
                reflectiveCurveToRelative(-0.45f, -1.0f, -1.0f, -1.0f)
                horizontalLineToRelative(-8.0f)
                moveTo(20.37f, 13.0f)
                horizontalLineToRelative(-3.74f)
                lineToRelative(1.87f, -4.36f)
                lineTo(20.37f, 13.0f)
                close()
                moveTo(7.37f, 13.0f)
                horizontalLineTo(3.63f)
                lineTo(5.5f, 8.64f)
                lineTo(7.37f, 13.0f)
                close()
                moveTo(12.0f, 6.0f)
                curveToRelative(-0.55f, 0f, -1.0f, -0.45f, -1.0f, -1.0f)
                curveToRelative(0f, -0.55f, 0.45f, -1.0f, 1f, -1.0f)
                reflectiveCurveToRelative(1f, 0.45f, 1f, 1f)
                curveTo(13.0f, 5.55f, 12.55f, 6.0f, 12.0f, 6.0f)
                close()
            }
        }.build()
        _balance = built
        return built
    }

private var _bedtime: ImageVector? = null

val Icons.Rounded.Bedtime: ImageVector
    get() {
        _bedtime?.let { return it }
        val built = ImageVector.Builder(
            name = "Bedtime",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
            autoMirror = false
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(11.65f, 3.46f)
                curveToRelative(0.27f, -0.71f, -0.36f, -1.45f, -1.12f, -1.34f)
                curveToRelative(-5.52f, 0.8f, -9.47f, 6.07f, -8.34f, 11.88f)
                curveToRelative(0.78f, 4.02f, 4.09f, 7.21f, 8.14f, 7.87f)
                curveToRelative(3.74f, 0.61f, 7.16f, -0.87f, 9.32f, -3.44f)
                curveToRelative(0.48f, -0.57f, 0.19f, -1.48f, -0.55f, -1.62f)
                curveTo(13.08f, 15.66f, 9.42f, 9.27f, 11.65f, 3.46f)
                close()
            }
        }.build()
        _bedtime = built
        return built
    }

private var _bluetoothAudio: ImageVector? = null

val Icons.Rounded.BluetoothAudio: ImageVector
    get() {
        _bluetoothAudio?.let { return it }
        val built = ImageVector.Builder(
            name = "BluetoothAudio",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
            autoMirror = false
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(15.98f, 10.28f)
                lineToRelative(-1.38f, 1.38f)
                curveToRelative(-0.2f, 0.2f, -0.2f, 0.51f, 0f, 0.71f)
                lineToRelative(1.38f, 1.38f)
                curveToRelative(0.28f, 0.28f, 0.75f, 0.15f, 0.85f, -0.23f)
                curveToRelative(0.11f, -0.5f, 0.17f, -1.0f, 0.17f, -1.52f)
                curveToRelative(0f, -0.51f, -0.06f, -1.01f, -0.18f, -1.48f)
                curveToRelative(-0.09f, -0.38f, -0.56f, -0.52f, -0.84f, -0.24f)
                close()
                moveTo(20.1f, 7.78f)
                curveToRelative(-0.25f, -0.55f, -0.98f, -0.67f, -1.4f, -0.24f)
                curveToRelative(-0.26f, 0.26f, -0.31f, 0.64f, -0.17f, 0.98f)
                curveToRelative(0.46f, 1.07f, 0.72f, 2.24f, 0.72f, 3.47f)
                curveToRelative(0f, 1.24f, -0.26f, 2.42f, -0.73f, 3.49f)
                curveToRelative(-0.14f, 0.32f, -0.09f, 0.69f, 0.16f, 0.94f)
                curveToRelative(0.41f, 0.41f, 1.1f, 0.29f, 1.35f, -0.23f)
                curveToRelative(0.63f, -1.3f, 0.98f, -2.76f, 0.98f, -4.3f)
                curveToRelative(-0.01f, -1.45f, -0.33f, -2.85f, -0.91f, -4.11f)
                close()
                moveTo(11.39f, 12.0f)
                lineToRelative(3.59f, -3.58f)
                curveToRelative(0.39f, -0.39f, 0.39f, -1.02f, 0f, -1.42f)
                lineToRelative(-4.29f, -4.29f)
                curveToRelative(-0.63f, -0.63f, -1.71f, -0.18f, -1.71f, 0.71f)
                lineTo(8.98f, 9.6f)
                lineTo(5.09f, 5.7f)
                curveToRelative(-0.39f, -0.39f, -1.02f, -0.39f, -1.41f, 0f)
                curveToRelative(-0.39f, 0.39f, -0.39f, 1.02f, 0f, 1.41f)
                lineTo(8.57f, 12.0f)
                lineToRelative(-4.89f, 4.89f)
                curveToRelative(-0.39f, 0.39f, -0.39f, 1.02f, 0f, 1.41f)
                curveToRelative(0.39f, 0.39f, 1.02f, 0.39f, 1.41f, 0f)
                lineToRelative(3.89f, -3.89f)
                verticalLineToRelative(6.18f)
                curveToRelative(0f, 0.89f, 1.08f, 1.34f, 1.71f, 0.71f)
                lineToRelative(4.3f, -4.3f)
                curveToRelative(0.39f, -0.39f, 0.39f, -1.02f, 0f, -1.42f)
                lineTo(11.39f, 12.0f)
                close()
                moveTo(10.98f, 5.83f)
                lineToRelative(1.88f, 1.88f)
                lineToRelative(-1.88f, 1.88f)
                lineTo(10.98f, 5.83f)
                close()
                moveTo(10.98f, 18.17f)
                verticalLineToRelative(-3.76f)
                lineToRelative(1.88f, 1.88f)
                lineToRelative(-1.88f, 1.88f)
                close()
            }
        }.build()
        _bluetoothAudio = built
        return built
    }

private var _deleteOutline: ImageVector? = null

val Icons.Rounded.DeleteOutline: ImageVector
    get() {
        _deleteOutline?.let { return it }
        val built = ImageVector.Builder(
            name = "DeleteOutline",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
            autoMirror = false
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(6.0f, 19.0f)
                curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                horizontalLineToRelative(8.0f)
                curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2.0f)
                lineTo(18.0f, 9.0f)
                curveToRelative(0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                lineTo(8.0f, 7.0f)
                curveToRelative(-1.1f, 0f, -2.0f, 0.9f, -2.0f, 2f)
                verticalLineToRelative(10.0f)
                close()
                moveTo(9.0f, 9.0f)
                horizontalLineToRelative(6.0f)
                curveToRelative(0.55f, 0f, 1f, 0.45f, 1f, 1f)
                verticalLineToRelative(8.0f)
                curveToRelative(0f, 0.55f, -0.45f, 1f, -1.0f, 1f)
                lineTo(9.0f, 19.0f)
                curveToRelative(-0.55f, 0f, -1.0f, -0.45f, -1.0f, -1.0f)
                verticalLineToRelative(-8.0f)
                curveToRelative(0f, -0.55f, 0.45f, -1.0f, 1f, -1.0f)
                close()
                moveTo(15.5f, 4.0f)
                lineToRelative(-0.71f, -0.71f)
                curveToRelative(-0.18f, -0.18f, -0.44f, -0.29f, -0.7f, -0.29f)
                lineTo(9.91f, 3.0f)
                curveToRelative(-0.26f, 0f, -0.52f, 0.11f, -0.7f, 0.29f)
                lineTo(8.5f, 4.0f)
                lineTo(6.0f, 4.0f)
                curveToRelative(-0.55f, 0f, -1.0f, 0.45f, -1.0f, 1f)
                reflectiveCurveToRelative(0.45f, 1f, 1f, 1f)
                horizontalLineToRelative(12.0f)
                curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1.0f)
                reflectiveCurveToRelative(-0.45f, -1.0f, -1.0f, -1.0f)
                horizontalLineToRelative(-2.5f)
                close()
            }
        }.build()
        _deleteOutline = built
        return built
    }

private var _equalizer: ImageVector? = null

val Icons.Rounded.Equalizer: ImageVector
    get() {
        _equalizer?.let { return it }
        val built = ImageVector.Builder(
            name = "Equalizer",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
            autoMirror = false
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12.0f, 20.0f)
                curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2.0f)
                lineTo(14.0f, 6.0f)
                curveToRelative(0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                reflectiveCurveToRelative(-2.0f, 0.9f, -2.0f, 2f)
                verticalLineToRelative(12.0f)
                curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                close()
                moveTo(6.0f, 20.0f)
                curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2.0f)
                verticalLineToRelative(-4.0f)
                curveToRelative(0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                reflectiveCurveToRelative(-2.0f, 0.9f, -2.0f, 2f)
                verticalLineToRelative(4.0f)
                curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                close()
                moveTo(16.0f, 11.0f)
                verticalLineToRelative(7.0f)
                curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                reflectiveCurveToRelative(2f, -0.9f, 2f, -2.0f)
                verticalLineToRelative(-7.0f)
                curveToRelative(0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                reflectiveCurveToRelative(-2.0f, 0.9f, -2.0f, 2f)
                close()
            }
        }.build()
        _equalizer = built
        return built
    }

private var _fileOpen: ImageVector? = null

val Icons.Rounded.FileOpen: ImageVector
    get() {
        _fileOpen?.let { return it }
        val built = ImageVector.Builder(
            name = "FileOpen",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
            autoMirror = false
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(13.17f, 2f)
                horizontalLineTo(6.0f)
                curveTo(4.9f, 2f, 4.0f, 2.9f, 4.0f, 4.0f)
                verticalLineToRelative(16.0f)
                curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                horizontalLineToRelative(9.0f)
                verticalLineToRelative(-6.0f)
                curveToRelative(0f, -1.1f, 0.9f, -2.0f, 2f, -2.0f)
                horizontalLineToRelative(3.0f)
                verticalLineTo(8.83f)
                curveToRelative(0f, -0.53f, -0.21f, -1.04f, -0.59f, -1.41f)
                lineToRelative(-4.83f, -4.83f)
                curveTo(14.21f, 2.21f, 13.7f, 2f, 13.17f, 2f)
                close()
                moveTo(13.0f, 8.0f)
                verticalLineTo(3.5f)
                lineTo(18.5f, 9.0f)
                horizontalLineTo(14.0f)
                curveTo(13.45f, 9.0f, 13.0f, 8.55f, 13.0f, 8.0f)
                close()
                moveTo(22.66f, 17.0f)
                curveToRelative(0f, 0.55f, -0.45f, 1f, -1.0f, 1f)
                horizontalLineToRelative(-1.24f)
                lineToRelative(2.24f, 2.24f)
                curveToRelative(0.39f, 0.39f, 0.39f, 1.02f, 0f, 1.41f)
                lineToRelative(0f, 0f)
                curveToRelative(-0.39f, 0.39f, -1.02f, 0.39f, -1.41f, 0f)
                lineTo(19.0f, 19.41f)
                lineToRelative(0f, 1.24f)
                curveToRelative(0f, 0.55f, -0.45f, 1f, -1.0f, 1f)
                curveToRelative(-0.55f, 0f, -1.0f, -0.45f, -1.0f, -1.0f)
                verticalLineTo(17.0f)
                curveToRelative(0f, -0.55f, 0.45f, -1.0f, 1f, -1.0f)
                horizontalLineToRelative(3.66f)
                curveTo(22.21f, 16.0f, 22.66f, 16.45f, 22.66f, 17.0f)
                close()
            }
        }.build()
        _fileOpen = built
        return built
    }

private var _folder: ImageVector? = null

val Icons.Rounded.Folder: ImageVector
    get() {
        _folder?.let { return it }
        val built = ImageVector.Builder(
            name = "Folder",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
            autoMirror = false
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(10.59f, 4.59f)
                curveTo(10.21f, 4.21f, 9.7f, 4.0f, 9.17f, 4.0f)
                horizontalLineTo(4.0f)
                curveToRelative(-1.1f, 0f, -1.99f, 0.9f, -1.99f, 2f)
                lineTo(2f, 18.0f)
                curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                horizontalLineToRelative(16.0f)
                curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2.0f)
                verticalLineTo(8.0f)
                curveToRelative(0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                horizontalLineToRelative(-8.0f)
                lineToRelative(-1.41f, -1.41f)
                close()
            }
        }.build()
        _folder = built
        return built
    }

private var _folderOpen: ImageVector? = null

val Icons.Rounded.FolderOpen: ImageVector
    get() {
        _folderOpen?.let { return it }
        val built = ImageVector.Builder(
            name = "FolderOpen",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
            autoMirror = false
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(20.0f, 6.0f)
                horizontalLineToRelative(-8.0f)
                lineToRelative(-1.41f, -1.41f)
                curveTo(10.21f, 4.21f, 9.7f, 4.0f, 9.17f, 4.0f)
                lineTo(4.0f, 4.0f)
                curveToRelative(-1.1f, 0f, -1.99f, 0.9f, -1.99f, 2f)
                lineTo(2f, 18.0f)
                curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                horizontalLineToRelative(16.0f)
                curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2.0f)
                lineTo(22.0f, 8.0f)
                curveToRelative(0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                close()
                moveTo(19.0f, 18.0f)
                lineTo(5.0f, 18.0f)
                curveToRelative(-0.55f, 0f, -1.0f, -0.45f, -1.0f, -1.0f)
                lineTo(4.0f, 9.0f)
                curveToRelative(0f, -0.55f, 0.45f, -1.0f, 1f, -1.0f)
                horizontalLineToRelative(14.0f)
                curveToRelative(0.55f, 0f, 1f, 0.45f, 1f, 1f)
                verticalLineToRelative(8.0f)
                curveToRelative(0f, 0.55f, -0.45f, 1f, -1.0f, 1f)
                close()
            }
        }.build()
        _folderOpen = built
        return built
    }

private var _graphicEq: ImageVector? = null

val Icons.Rounded.GraphicEq: ImageVector
    get() {
        _graphicEq?.let { return it }
        val built = ImageVector.Builder(
            name = "GraphicEq",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
            autoMirror = false
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(8.0f, 18.0f)
                curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1.0f)
                lineTo(9.0f, 7.0f)
                curveToRelative(0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
                reflectiveCurveToRelative(-1.0f, 0.45f, -1.0f, 1f)
                verticalLineToRelative(10.0f)
                curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
                close()
                moveTo(12.0f, 22.0f)
                curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1.0f)
                lineTo(13.0f, 3.0f)
                curveToRelative(0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
                reflectiveCurveToRelative(-1.0f, 0.45f, -1.0f, 1f)
                verticalLineToRelative(18.0f)
                curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
                close()
                moveTo(4.0f, 14.0f)
                curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1.0f)
                verticalLineToRelative(-2.0f)
                curveToRelative(0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
                reflectiveCurveToRelative(-1.0f, 0.45f, -1.0f, 1f)
                verticalLineToRelative(2f)
                curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
                close()
                moveTo(16.0f, 18.0f)
                curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1.0f)
                lineTo(17.0f, 7.0f)
                curveToRelative(0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
                reflectiveCurveToRelative(-1.0f, 0.45f, -1.0f, 1f)
                verticalLineToRelative(10.0f)
                curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
                close()
                moveTo(19.0f, 11.0f)
                verticalLineToRelative(2f)
                curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
                reflectiveCurveToRelative(1f, -0.45f, 1f, -1.0f)
                verticalLineToRelative(-2.0f)
                curveToRelative(0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
                reflectiveCurveToRelative(-1.0f, 0.45f, -1.0f, 1f)
                close()
            }
        }.build()
        _graphicEq = built
        return built
    }

private var _headphones: ImageVector? = null

val Icons.Rounded.Headphones: ImageVector
    get() {
        _headphones?.let { return it }
        val built = ImageVector.Builder(
            name = "Headphones",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
            autoMirror = false
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(3.0f, 12.0f)
                verticalLineToRelative(7.0f)
                curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                horizontalLineToRelative(2f)
                curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2.0f)
                verticalLineToRelative(-4.0f)
                curveToRelative(0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                horizontalLineTo(5.0f)
                verticalLineToRelative(-1.0f)
                curveToRelative(0f, -3.87f, 3.13f, -7.0f, 7.0f, -7.0f)
                reflectiveCurveToRelative(7.0f, 3.13f, 7.0f, 7.0f)
                verticalLineToRelative(1f)
                horizontalLineToRelative(-2.0f)
                curveToRelative(-1.1f, 0f, -2.0f, 0.9f, -2.0f, 2f)
                verticalLineToRelative(4.0f)
                curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                horizontalLineToRelative(2f)
                curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2.0f)
                verticalLineToRelative(-7.0f)
                curveToRelative(0f, -4.97f, -4.03f, -9.0f, -9.0f, -9.0f)
                reflectiveCurveTo(3.0f, 7.03f, 3.0f, 12.0f)
                close()
            }
        }.build()
        _headphones = built
        return built
    }

private var _history: ImageVector? = null

val Icons.Rounded.History: ImageVector
    get() {
        _history?.let { return it }
        val built = ImageVector.Builder(
            name = "History",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
            autoMirror = false
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(13.26f, 3.0f)
                curveTo(8.17f, 2.86f, 4.0f, 6.95f, 4.0f, 12.0f)
                lineTo(2.21f, 12.0f)
                curveToRelative(-0.45f, 0f, -0.67f, 0.54f, -0.35f, 0.85f)
                lineToRelative(2.79f, 2.8f)
                curveToRelative(0.2f, 0.2f, 0.51f, 0.2f, 0.71f, 0f)
                lineToRelative(2.79f, -2.8f)
                curveToRelative(0.31f, -0.31f, 0.09f, -0.85f, -0.36f, -0.85f)
                lineTo(6.0f, 12.0f)
                curveToRelative(0f, -3.9f, 3.18f, -7.05f, 7.1f, -7.0f)
                curveToRelative(3.72f, 0.05f, 6.85f, 3.18f, 6.9f, 6.9f)
                curveToRelative(0.05f, 3.91f, -3.1f, 7.1f, -7.0f, 7.1f)
                curveToRelative(-1.61f, 0f, -3.1f, -0.55f, -4.28f, -1.48f)
                curveToRelative(-0.4f, -0.31f, -0.96f, -0.28f, -1.32f, 0.08f)
                curveToRelative(-0.42f, 0.42f, -0.39f, 1.13f, 0.08f, 1.49f)
                curveTo(9.0f, 20.29f, 10.91f, 21.0f, 13.0f, 21.0f)
                curveToRelative(5.05f, 0f, 9.14f, -4.17f, 9.0f, -9.26f)
                curveToRelative(-0.13f, -4.69f, -4.05f, -8.61f, -8.74f, -8.74f)
                close()
                moveTo(12.75f, 8.0f)
                curveToRelative(-0.41f, 0f, -0.75f, 0.34f, -0.75f, 0.75f)
                verticalLineToRelative(3.68f)
                curveToRelative(0f, 0.35f, 0.19f, 0.68f, 0.49f, 0.86f)
                lineToRelative(3.12f, 1.85f)
                curveToRelative(0.36f, 0.21f, 0.82f, 0.09f, 1.03f, -0.26f)
                curveToRelative(0.21f, -0.36f, 0.09f, -0.82f, -0.26f, -1.03f)
                lineToRelative(-2.88f, -1.71f)
                verticalLineToRelative(-3.4f)
                curveToRelative(0f, -0.4f, -0.34f, -0.74f, -0.75f, -0.74f)
                close()
            }
        }.build()
        _history = built
        return built
    }

private var _image: ImageVector? = null

val Icons.Rounded.Image: ImageVector
    get() {
        _image?.let { return it }
        val built = ImageVector.Builder(
            name = "Image",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
            autoMirror = false
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(21.0f, 19.0f)
                verticalLineTo(5.0f)
                curveToRelative(0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                horizontalLineTo(5.0f)
                curveToRelative(-1.1f, 0f, -2.0f, 0.9f, -2.0f, 2f)
                verticalLineToRelative(14.0f)
                curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                horizontalLineToRelative(14.0f)
                curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2.0f)
                close()
                moveTo(8.9f, 13.98f)
                lineToRelative(2.1f, 2.53f)
                lineToRelative(3.1f, -3.99f)
                curveToRelative(0.2f, -0.26f, 0.6f, -0.26f, 0.8f, 0.01f)
                lineToRelative(3.51f, 4.68f)
                curveToRelative(0.25f, 0.33f, 0.01f, 0.8f, -0.4f, 0.8f)
                horizontalLineTo(6.02f)
                curveToRelative(-0.42f, 0f, -0.65f, -0.48f, -0.39f, -0.81f)
                lineTo(8.12f, 14.0f)
                curveToRelative(0.19f, -0.26f, 0.57f, -0.27f, 0.78f, -0.02f)
                close()
            }
        }.build()
        _image = built
        return built
    }

private var _insights: ImageVector? = null

val Icons.Rounded.Insights: ImageVector
    get() {
        _insights?.let { return it }
        val built = ImageVector.Builder(
            name = "Insights",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
            autoMirror = false
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(21.0f, 8.0f)
                curveToRelative(-1.45f, 0f, -2.26f, 1.44f, -1.93f, 2.51f)
                lineToRelative(-3.55f, 3.56f)
                curveToRelative(-0.3f, -0.09f, -0.74f, -0.09f, -1.04f, 0f)
                lineToRelative(-2.55f, -2.55f)
                curveTo(12.27f, 10.45f, 11.46f, 9.0f, 10.0f, 9.0f)
                curveToRelative(-1.45f, 0f, -2.27f, 1.44f, -1.93f, 2.52f)
                lineToRelative(-4.56f, 4.55f)
                curveTo(2.44f, 15.74f, 1f, 16.55f, 1f, 18.0f)
                curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                curveToRelative(1.45f, 0f, 2.26f, -1.44f, 1.93f, -2.51f)
                lineToRelative(4.55f, -4.56f)
                curveToRelative(0.3f, 0.09f, 0.74f, 0.09f, 1.04f, 0f)
                lineToRelative(2.55f, 2.55f)
                curveTo(12.73f, 16.55f, 13.54f, 18.0f, 15.0f, 18.0f)
                curveToRelative(1.45f, 0f, 2.27f, -1.44f, 1.93f, -2.52f)
                lineToRelative(3.56f, -3.55f)
                curveTo(21.56f, 12.26f, 23.0f, 11.45f, 23.0f, 10.0f)
                curveTo(23.0f, 8.9f, 22.1f, 8.0f, 21.0f, 8.0f)
                close()
            }
            path(fill = SolidColor(Color.Black)) {
                moveTo(15.0f, 9.0f)
                lineToRelative(0.94f, -2.07f)
                lineToRelative(2.06f, -0.93f)
                lineToRelative(-2.06f, -0.93f)
                lineToRelative(-0.94f, -2.07f)
                lineToRelative(-0.92f, 2.07f)
                lineToRelative(-2.08f, 0.93f)
                lineToRelative(2.08f, 0.93f)
                close()
            }
            path(fill = SolidColor(Color.Black)) {
                moveTo(3.5f, 11.0f)
                lineToRelative(0.5f, -2.0f)
                lineToRelative(2f, -0.5f)
                lineToRelative(-2.0f, -0.5f)
                lineToRelative(-0.5f, -2.0f)
                lineToRelative(-0.5f, 2f)
                lineToRelative(-2.0f, 0.5f)
                lineToRelative(2f, 0.5f)
                close()
            }
        }.build()
        _insights = built
        return built
    }

private var _libraryMusic: ImageVector? = null

val Icons.Rounded.LibraryMusic: ImageVector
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
                moveTo(17.0f, 7.0f)
                horizontalLineToRelative(-2.0f)
                verticalLineToRelative(5.37f)
                curveToRelative(0f, 1.27f, -0.9f, 2.44f, -2.16f, 2.6f)
                curveToRelative(-1.69f, 0.23f, -3.11f, -1.25f, -2.8f, -2.95f)
                curveToRelative(0.2f, -1.1f, 1.18f, -1.95f, 2.3f, -2.02f)
                curveToRelative(0.63f, -0.04f, 1.2f, 0.16f, 1.66f, 0.51f)
                lineTo(14.0f, 6.0f)
                curveToRelative(0f, -0.55f, 0.45f, -1.0f, 1f, -1.0f)
                horizontalLineToRelative(2f)
                curveToRelative(0.55f, 0f, 1f, 0.45f, 1f, 1f)
                reflectiveCurveToRelative(-0.45f, 1f, -1.0f, 1f)
                close()
                moveTo(3.0f, 6.0f)
                curveToRelative(-0.55f, 0f, -1.0f, 0.45f, -1.0f, 1f)
                verticalLineToRelative(13.0f)
                curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                horizontalLineToRelative(13.0f)
                curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1.0f)
                reflectiveCurveToRelative(-0.45f, -1.0f, -1.0f, -1.0f)
                lineTo(5.0f, 20.0f)
                curveToRelative(-0.55f, 0f, -1.0f, -0.45f, -1.0f, -1.0f)
                lineTo(4.0f, 7.0f)
                curveToRelative(0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
                close()
            }
        }.build()
        _libraryMusic = built
        return built
    }

private var _lyrics: ImageVector? = null

val Icons.Rounded.Lyrics: ImageVector
    get() {
        _lyrics?.let { return it }
        val built = ImageVector.Builder(
            name = "Lyrics",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
            autoMirror = false
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(14.0f, 9.0f)
                curveToRelative(0f, -2.04f, 1.24f, -3.79f, 3.0f, -4.57f)
                verticalLineTo(4.0f)
                curveToRelative(0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                horizontalLineTo(4.0f)
                curveTo(2.9f, 2f, 2.01f, 2.9f, 2.01f, 4.0f)
                lineTo(2f, 22.0f)
                lineToRelative(4.0f, -4.0f)
                horizontalLineToRelative(9.0f)
                curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2.0f)
                verticalLineToRelative(-2.42f)
                curveTo(15.24f, 12.8f, 14.0f, 11.05f, 14.0f, 9.0f)
                close()
                moveTo(10.0f, 14.0f)
                horizontalLineTo(6.0f)
                verticalLineToRelative(-2.0f)
                horizontalLineToRelative(4.0f)
                verticalLineTo(14.0f)
                close()
                moveTo(13.0f, 11.0f)
                horizontalLineTo(6.0f)
                verticalLineTo(9.0f)
                horizontalLineToRelative(7.0f)
                verticalLineTo(11.0f)
                close()
                moveTo(13.0f, 8.0f)
                horizontalLineTo(6.0f)
                verticalLineTo(6.0f)
                horizontalLineToRelative(7.0f)
                verticalLineTo(8.0f)
                close()
            }
            path(fill = SolidColor(Color.Black)) {
                moveTo(20.0f, 6.18f)
                curveTo(19.69f, 6.07f, 19.35f, 6.0f, 19.0f, 6.0f)
                curveToRelative(-1.66f, 0f, -3.0f, 1.34f, -3.0f, 3.0f)
                curveToRelative(0f, 1.66f, 1.34f, 3.0f, 3.0f, 3.0f)
                reflectiveCurveToRelative(3.0f, -1.34f, 3.0f, -3.0f)
                verticalLineTo(3.0f)
                horizontalLineToRelative(2f)
                verticalLineTo(1f)
                horizontalLineToRelative(-4.0f)
                verticalLineTo(6.18f)
                close()
            }
        }.build()
        _lyrics = built
        return built
    }

private var _newReleases: ImageVector? = null

val Icons.Rounded.NewReleases: ImageVector
    get() {
        _newReleases?.let { return it }
        val built = ImageVector.Builder(
            name = "NewReleases",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
            autoMirror = false
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(22.42f, 11.34f)
                lineToRelative(-1.86f, -2.12f)
                lineToRelative(0.26f, -2.81f)
                curveToRelative(0.05f, -0.5f, -0.29f, -0.96f, -0.77f, -1.07f)
                lineToRelative(-2.76f, -0.63f)
                lineToRelative(-1.44f, -2.43f)
                curveToRelative(-0.26f, -0.43f, -0.79f, -0.61f, -1.25f, -0.41f)
                lineTo(12.0f, 3.0f)
                lineTo(9.41f, 1.89f)
                curveToRelative(-0.46f, -0.2f, -1.0f, -0.02f, -1.25f, 0.41f)
                lineTo(6.71f, 4.72f)
                lineToRelative(-2.75f, 0.62f)
                curveToRelative(-0.49f, 0.11f, -0.83f, 0.56f, -0.78f, 1.07f)
                lineToRelative(0.26f, 2.8f)
                lineToRelative(-1.86f, 2.13f)
                curveToRelative(-0.33f, 0.38f, -0.33f, 0.94f, 0f, 1.32f)
                lineToRelative(1.86f, 2.12f)
                lineToRelative(-0.26f, 2.82f)
                curveToRelative(-0.05f, 0.5f, 0.29f, 0.96f, 0.77f, 1.07f)
                lineToRelative(2.76f, 0.63f)
                lineToRelative(1.44f, 2.42f)
                curveToRelative(0.26f, 0.43f, 0.79f, 0.61f, 1.26f, 0.41f)
                lineTo(12.0f, 21.0f)
                lineToRelative(2.59f, 1.11f)
                curveToRelative(0.46f, 0.2f, 1f, 0.02f, 1.25f, -0.41f)
                lineToRelative(1.44f, -2.43f)
                lineToRelative(2.76f, -0.63f)
                curveToRelative(0.49f, -0.11f, 0.82f, -0.57f, 0.77f, -1.07f)
                lineToRelative(-0.26f, -2.81f)
                lineToRelative(1.86f, -2.12f)
                curveToRelative(0.34f, -0.36f, 0.34f, -0.92f, 0.01f, -1.3f)
                close()
                moveTo(13.0f, 17.0f)
                horizontalLineToRelative(-2.0f)
                verticalLineToRelative(-2.0f)
                horizontalLineToRelative(2f)
                verticalLineToRelative(2f)
                close()
                moveTo(12.0f, 13.0f)
                curveToRelative(-0.55f, 0f, -1.0f, -0.45f, -1.0f, -1.0f)
                lineTo(11.0f, 8.0f)
                curveToRelative(0f, -0.55f, 0.45f, -1.0f, 1f, -1.0f)
                reflectiveCurveToRelative(1f, 0.45f, 1f, 1f)
                verticalLineToRelative(4.0f)
                curveToRelative(0f, 0.55f, -0.45f, 1f, -1.0f, 1f)
                close()
            }
        }.build()
        _newReleases = built
        return built
    }

private var _palette: ImageVector? = null

val Icons.Rounded.Palette: ImageVector
    get() {
        _palette?.let { return it }
        val built = ImageVector.Builder(
            name = "Palette",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
            autoMirror = false
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12.0f, 2f)
                curveTo(6.49f, 2f, 2f, 6.49f, 2f, 12.0f)
                reflectiveCurveToRelative(4.49f, 10.0f, 10.0f, 10.0f)
                curveToRelative(1.38f, 0f, 2.5f, -1.12f, 2.5f, -2.5f)
                curveToRelative(0f, -0.61f, -0.23f, -1.2f, -0.64f, -1.67f)
                curveToRelative(-0.08f, -0.1f, -0.13f, -0.21f, -0.13f, -0.33f)
                curveToRelative(0f, -0.28f, 0.22f, -0.5f, 0.5f, -0.5f)
                horizontalLineTo(16.0f)
                curveToRelative(3.31f, 0f, 6.0f, -2.69f, 6.0f, -6.0f)
                curveTo(22.0f, 6.04f, 17.51f, 2f, 12.0f, 2f)
                close()
                moveTo(17.5f, 13.0f)
                curveToRelative(-0.83f, 0f, -1.5f, -0.67f, -1.5f, -1.5f)
                curveToRelative(0f, -0.83f, 0.67f, -1.5f, 1.5f, -1.5f)
                reflectiveCurveToRelative(1.5f, 0.67f, 1.5f, 1.5f)
                curveTo(19.0f, 12.33f, 18.33f, 13.0f, 17.5f, 13.0f)
                close()
                moveTo(14.5f, 9.0f)
                curveTo(13.67f, 9.0f, 13.0f, 8.33f, 13.0f, 7.5f)
                curveTo(13.0f, 6.67f, 13.67f, 6.0f, 14.5f, 6.0f)
                reflectiveCurveTo(16.0f, 6.67f, 16.0f, 7.5f)
                curveTo(16.0f, 8.33f, 15.33f, 9.0f, 14.5f, 9.0f)
                close()
                moveTo(5.0f, 11.5f)
                curveTo(5.0f, 10.67f, 5.67f, 10.0f, 6.5f, 10.0f)
                reflectiveCurveTo(8.0f, 10.67f, 8.0f, 11.5f)
                curveTo(8.0f, 12.33f, 7.33f, 13.0f, 6.5f, 13.0f)
                reflectiveCurveTo(5.0f, 12.33f, 5.0f, 11.5f)
                close()
                moveTo(11.0f, 7.5f)
                curveTo(11.0f, 8.33f, 10.33f, 9.0f, 9.5f, 9.0f)
                reflectiveCurveTo(8.0f, 8.33f, 8.0f, 7.5f)
                curveTo(8.0f, 6.67f, 8.67f, 6.0f, 9.5f, 6.0f)
                reflectiveCurveTo(11.0f, 6.67f, 11.0f, 7.5f)
                close()
            }
        }.build()
        _palette = built
        return built
    }

private var _pause: ImageVector? = null

val Icons.Rounded.Pause: ImageVector
    get() {
        _pause?.let { return it }
        val built = ImageVector.Builder(
            name = "Pause",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
            autoMirror = false
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(8.0f, 19.0f)
                curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2.0f)
                lineTo(10.0f, 7.0f)
                curveToRelative(0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                reflectiveCurveToRelative(-2.0f, 0.9f, -2.0f, 2f)
                verticalLineToRelative(10.0f)
                curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                close()
                moveTo(14.0f, 7.0f)
                verticalLineToRelative(10.0f)
                curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                reflectiveCurveToRelative(2f, -0.9f, 2f, -2.0f)
                lineTo(18.0f, 7.0f)
                curveToRelative(0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                reflectiveCurveToRelative(-2.0f, 0.9f, -2.0f, 2f)
                close()
            }
        }.build()
        _pause = built
        return built
    }

private var _repeat: ImageVector? = null

val Icons.Rounded.Repeat: ImageVector
    get() {
        _repeat?.let { return it }
        val built = ImageVector.Builder(
            name = "Repeat",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
            autoMirror = false
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(7.0f, 7.0f)
                horizontalLineToRelative(10.0f)
                verticalLineToRelative(1.79f)
                curveToRelative(0f, 0.45f, 0.54f, 0.67f, 0.85f, 0.35f)
                lineToRelative(2.79f, -2.79f)
                curveToRelative(0.2f, -0.2f, 0.2f, -0.51f, 0f, -0.71f)
                lineToRelative(-2.79f, -2.79f)
                curveToRelative(-0.31f, -0.31f, -0.85f, -0.09f, -0.85f, 0.36f)
                lineTo(17.0f, 5.0f)
                lineTo(6.0f, 5.0f)
                curveToRelative(-0.55f, 0f, -1.0f, 0.45f, -1.0f, 1f)
                verticalLineToRelative(4.0f)
                curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
                reflectiveCurveToRelative(1f, -0.45f, 1f, -1.0f)
                lineTo(7.0f, 7.0f)
                close()
                moveTo(17.0f, 17.0f)
                lineTo(7.0f, 17.0f)
                verticalLineToRelative(-1.79f)
                curveToRelative(0f, -0.45f, -0.54f, -0.67f, -0.85f, -0.35f)
                lineToRelative(-2.79f, 2.79f)
                curveToRelative(-0.2f, 0.2f, -0.2f, 0.51f, 0f, 0.71f)
                lineToRelative(2.79f, 2.79f)
                curveToRelative(0.31f, 0.31f, 0.85f, 0.09f, 0.85f, -0.36f)
                lineTo(7.0f, 19.0f)
                horizontalLineToRelative(11.0f)
                curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1.0f)
                verticalLineToRelative(-4.0f)
                curveToRelative(0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
                reflectiveCurveToRelative(-1.0f, 0.45f, -1.0f, 1f)
                verticalLineToRelative(3.0f)
                close()
            }
        }.build()
        _repeat = built
        return built
    }

private var _repeatOne: ImageVector? = null

val Icons.Rounded.RepeatOne: ImageVector
    get() {
        _repeatOne?.let { return it }
        val built = ImageVector.Builder(
            name = "RepeatOne",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
            autoMirror = false
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(7.0f, 7.0f)
                horizontalLineToRelative(10.0f)
                verticalLineToRelative(1.79f)
                curveToRelative(0f, 0.45f, 0.54f, 0.67f, 0.85f, 0.35f)
                lineToRelative(2.79f, -2.79f)
                curveToRelative(0.2f, -0.2f, 0.2f, -0.51f, 0f, -0.71f)
                lineToRelative(-2.79f, -2.79f)
                curveToRelative(-0.31f, -0.31f, -0.85f, -0.09f, -0.85f, 0.36f)
                lineTo(17.0f, 5.0f)
                lineTo(6.0f, 5.0f)
                curveToRelative(-0.55f, 0f, -1.0f, 0.45f, -1.0f, 1f)
                verticalLineToRelative(4.0f)
                curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
                reflectiveCurveToRelative(1f, -0.45f, 1f, -1.0f)
                lineTo(7.0f, 7.0f)
                close()
                moveTo(17.0f, 17.0f)
                lineTo(7.0f, 17.0f)
                verticalLineToRelative(-1.79f)
                curveToRelative(0f, -0.45f, -0.54f, -0.67f, -0.85f, -0.35f)
                lineToRelative(-2.79f, 2.79f)
                curveToRelative(-0.2f, 0.2f, -0.2f, 0.51f, 0f, 0.71f)
                lineToRelative(2.79f, 2.79f)
                curveToRelative(0.31f, 0.31f, 0.85f, 0.09f, 0.85f, -0.36f)
                lineTo(7.0f, 19.0f)
                horizontalLineToRelative(11.0f)
                curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1.0f)
                verticalLineToRelative(-4.0f)
                curveToRelative(0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
                reflectiveCurveToRelative(-1.0f, 0.45f, -1.0f, 1f)
                verticalLineToRelative(3.0f)
                close()
                moveTo(13.0f, 14.25f)
                lineTo(13.0f, 9.81f)
                curveToRelative(0f, -0.45f, -0.36f, -0.81f, -0.81f, -0.81f)
                curveToRelative(-0.13f, 0f, -0.25f, 0.03f, -0.36f, 0.09f)
                lineToRelative(-1.49f, 0.74f)
                curveToRelative(-0.21f, 0.1f, -0.34f, 0.32f, -0.34f, 0.55f)
                curveToRelative(0f, 0.34f, 0.28f, 0.62f, 0.62f, 0.62f)
                horizontalLineToRelative(0.88f)
                verticalLineToRelative(3.25f)
                curveToRelative(0f, 0.41f, 0.34f, 0.75f, 0.75f, 0.75f)
                reflectiveCurveToRelative(0.75f, -0.34f, 0.75f, -0.75f)
                close()
            }
        }.build()
        _repeatOne = built
        return built
    }

private var _restartAlt: ImageVector? = null

val Icons.Rounded.RestartAlt: ImageVector
    get() {
        _restartAlt?.let { return it }
        val built = ImageVector.Builder(
            name = "RestartAlt",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
            autoMirror = false
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12.0f, 5.0f)
                verticalLineTo(3.21f)
                curveToRelative(0f, -0.45f, -0.54f, -0.67f, -0.85f, -0.35f)
                lineTo(8.35f, 5.65f)
                curveToRelative(-0.2f, 0.2f, -0.2f, 0.51f, 0f, 0.71f)
                lineToRelative(2.79f, 2.79f)
                curveTo(11.46f, 9.46f, 12.0f, 9.24f, 12.0f, 8.79f)
                verticalLineTo(7.0f)
                curveToRelative(3.31f, 0f, 6.0f, 2.69f, 6.0f, 6.0f)
                curveToRelative(0f, 2.72f, -1.83f, 5.02f, -4.31f, 5.75f)
                curveTo(13.27f, 18.87f, 13.0f, 19.27f, 13.0f, 19.7f)
                verticalLineToRelative(0f)
                curveToRelative(0f, 0.65f, 0.62f, 1.16f, 1.25f, 0.97f)
                curveTo(17.57f, 19.7f, 20.0f, 16.64f, 20.0f, 13.0f)
                curveTo(20.0f, 8.58f, 16.42f, 5.0f, 12.0f, 5.0f)
                close()
            }
            path(fill = SolidColor(Color.Black)) {
                moveTo(6.0f, 13.0f)
                curveToRelative(0f, -1.34f, 0.44f, -2.58f, 1.19f, -3.59f)
                curveToRelative(0.3f, -0.4f, 0.26f, -0.95f, -0.09f, -1.31f)
                lineToRelative(0f, 0f)
                curveTo(6.68f, 7.68f, 5.96f, 7.72f, 5.6f, 8.2f)
                curveTo(4.6f, 9.54f, 4.0f, 11.2f, 4.0f, 13.0f)
                curveToRelative(0f, 3.64f, 2.43f, 6.7f, 5.75f, 7.67f)
                curveTo(10.38f, 20.86f, 11.0f, 20.35f, 11.0f, 19.7f)
                verticalLineToRelative(0f)
                curveToRelative(0f, -0.43f, -0.27f, -0.83f, -0.69f, -0.95f)
                curveTo(7.83f, 18.02f, 6.0f, 15.72f, 6.0f, 13.0f)
                close()
            }
        }.build()
        _restartAlt = built
        return built
    }

private var _restore: ImageVector? = null

val Icons.Rounded.Restore: ImageVector
    get() {
        _restore?.let { return it }
        val built = ImageVector.Builder(
            name = "Restore",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
            autoMirror = false
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(13.25f, 3.0f)
                curveToRelative(-5.09f, -0.14f, -9.26f, 3.94f, -9.26f, 9.0f)
                lineTo(2.2f, 12.0f)
                curveToRelative(-0.45f, 0f, -0.67f, 0.54f, -0.35f, 0.85f)
                lineToRelative(2.79f, 2.8f)
                curveToRelative(0.2f, 0.2f, 0.51f, 0.2f, 0.71f, 0f)
                lineToRelative(2.79f, -2.8f)
                curveToRelative(0.32f, -0.31f, 0.09f, -0.85f, -0.35f, -0.85f)
                horizontalLineToRelative(-1.8f)
                curveToRelative(0f, -3.9f, 3.18f, -7.05f, 7.1f, -7.0f)
                curveToRelative(3.72f, 0.05f, 6.85f, 3.18f, 6.9f, 6.9f)
                curveToRelative(0.05f, 3.91f, -3.1f, 7.1f, -7.0f, 7.1f)
                curveToRelative(-1.61f, 0f, -3.1f, -0.55f, -4.28f, -1.48f)
                curveToRelative(-0.4f, -0.31f, -0.96f, -0.28f, -1.32f, 0.08f)
                curveToRelative(-0.42f, 0.43f, -0.39f, 1.13f, 0.08f, 1.5f)
                curveToRelative(1.52f, 1.19f, 3.44f, 1.9f, 5.52f, 1.9f)
                curveToRelative(5.05f, 0f, 9.14f, -4.17f, 9.0f, -9.26f)
                curveToRelative(-0.13f, -4.69f, -4.05f, -8.61f, -8.74f, -8.74f)
                close()
                moveTo(12.74f, 8.0f)
                curveToRelative(-0.41f, 0f, -0.75f, 0.34f, -0.75f, 0.75f)
                verticalLineToRelative(3.68f)
                curveToRelative(0f, 0.35f, 0.19f, 0.68f, 0.49f, 0.86f)
                lineToRelative(3.12f, 1.85f)
                curveToRelative(0.36f, 0.21f, 0.82f, 0.09f, 1.03f, -0.26f)
                curveToRelative(0.21f, -0.36f, 0.09f, -0.82f, -0.26f, -1.03f)
                lineToRelative(-2.88f, -1.71f)
                verticalLineToRelative(-3.4f)
                curveToRelative(0f, -0.4f, -0.33f, -0.74f, -0.75f, -0.74f)
                close()
            }
        }.build()
        _restore = built
        return built
    }

private var _schedule: ImageVector? = null

val Icons.Rounded.Schedule: ImageVector
    get() {
        _schedule?.let { return it }
        val built = ImageVector.Builder(
            name = "Schedule",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
            autoMirror = false
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(11.99f, 2f)
                curveTo(6.47f, 2f, 2f, 6.48f, 2f, 12.0f)
                reflectiveCurveToRelative(4.47f, 10.0f, 9.99f, 10.0f)
                curveTo(17.52f, 22.0f, 22.0f, 17.52f, 22.0f, 12.0f)
                reflectiveCurveTo(17.52f, 2f, 11.99f, 2f)
                close()
                moveTo(12.0f, 20.0f)
                curveToRelative(-4.42f, 0f, -8.0f, -3.58f, -8.0f, -8.0f)
                reflectiveCurveToRelative(3.58f, -8.0f, 8.0f, -8.0f)
                reflectiveCurveToRelative(8.0f, 3.58f, 8.0f, 8.0f)
                reflectiveCurveToRelative(-3.58f, 8.0f, -8.0f, 8.0f)
                close()
                moveTo(11.78f, 7.0f)
                horizontalLineToRelative(-0.06f)
                curveToRelative(-0.4f, 0f, -0.72f, 0.32f, -0.72f, 0.72f)
                verticalLineToRelative(4.72f)
                curveToRelative(0f, 0.35f, 0.18f, 0.68f, 0.49f, 0.86f)
                lineToRelative(4.15f, 2.49f)
                curveToRelative(0.34f, 0.2f, 0.78f, 0.1f, 0.98f, -0.24f)
                curveToRelative(0.21f, -0.34f, 0.1f, -0.79f, -0.25f, -0.99f)
                lineToRelative(-3.87f, -2.3f)
                lineTo(12.5f, 7.72f)
                curveToRelative(0f, -0.4f, -0.32f, -0.72f, -0.72f, -0.72f)
                close()
            }
        }.build()
        _schedule = built
        return built
    }

private var _shuffle: ImageVector? = null

val Icons.Rounded.Shuffle: ImageVector
    get() {
        _shuffle?.let { return it }
        val built = ImageVector.Builder(
            name = "Shuffle",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
            autoMirror = false
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(10.59f, 9.17f)
                lineTo(6.12f, 4.7f)
                curveToRelative(-0.39f, -0.39f, -1.02f, -0.39f, -1.41f, 0f)
                curveToRelative(-0.39f, 0.39f, -0.39f, 1.02f, 0f, 1.41f)
                lineToRelative(4.46f, 4.46f)
                lineToRelative(1.42f, -1.4f)
                close()
                moveTo(15.35f, 4.85f)
                lineToRelative(1.19f, 1.19f)
                lineTo(4.7f, 17.88f)
                curveToRelative(-0.39f, 0.39f, -0.39f, 1.02f, 0f, 1.41f)
                curveToRelative(0.39f, 0.39f, 1.02f, 0.39f, 1.41f, 0f)
                lineTo(17.96f, 7.46f)
                lineToRelative(1.19f, 1.19f)
                curveToRelative(0.31f, 0.31f, 0.85f, 0.09f, 0.85f, -0.36f)
                lineTo(20.0f, 4.5f)
                curveToRelative(0f, -0.28f, -0.22f, -0.5f, -0.5f, -0.5f)
                horizontalLineToRelative(-3.79f)
                curveToRelative(-0.45f, 0f, -0.67f, 0.54f, -0.36f, 0.85f)
                close()
                moveTo(14.83f, 13.41f)
                lineToRelative(-1.41f, 1.41f)
                lineToRelative(3.13f, 3.13f)
                lineToRelative(-1.2f, 1.2f)
                curveToRelative(-0.31f, 0.31f, -0.09f, 0.85f, 0.36f, 0.85f)
                horizontalLineToRelative(3.79f)
                curveToRelative(0.28f, 0f, 0.5f, -0.22f, 0.5f, -0.5f)
                verticalLineToRelative(-3.79f)
                curveToRelative(0f, -0.45f, -0.54f, -0.67f, -0.85f, -0.35f)
                lineToRelative(-1.19f, 1.19f)
                lineToRelative(-3.13f, -3.14f)
                close()
            }
        }.build()
        _shuffle = built
        return built
    }

private var _skipNext: ImageVector? = null

val Icons.Rounded.SkipNext: ImageVector
    get() {
        _skipNext?.let { return it }
        val built = ImageVector.Builder(
            name = "SkipNext",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
            autoMirror = false
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(7.58f, 16.89f)
                lineToRelative(5.77f, -4.07f)
                curveToRelative(0.56f, -0.4f, 0.56f, -1.24f, 0f, -1.63f)
                lineTo(7.58f, 7.11f)
                curveTo(6.91f, 6.65f, 6.0f, 7.12f, 6.0f, 7.93f)
                verticalLineToRelative(8.14f)
                curveToRelative(0f, 0.81f, 0.91f, 1.28f, 1.58f, 0.82f)
                close()
                moveTo(16.0f, 7.0f)
                verticalLineToRelative(10.0f)
                curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
                reflectiveCurveToRelative(1f, -0.45f, 1f, -1.0f)
                verticalLineTo(7.0f)
                curveToRelative(0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
                reflectiveCurveToRelative(-1.0f, 0.45f, -1.0f, 1f)
                close()
            }
        }.build()
        _skipNext = built
        return built
    }

private var _skipPrevious: ImageVector? = null

val Icons.Rounded.SkipPrevious: ImageVector
    get() {
        _skipPrevious?.let { return it }
        val built = ImageVector.Builder(
            name = "SkipPrevious",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
            autoMirror = false
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(7.0f, 6.0f)
                curveToRelative(0.55f, 0f, 1f, 0.45f, 1f, 1f)
                verticalLineToRelative(10.0f)
                curveToRelative(0f, 0.55f, -0.45f, 1f, -1.0f, 1f)
                reflectiveCurveToRelative(-1.0f, -0.45f, -1.0f, -1.0f)
                lineTo(6.0f, 7.0f)
                curveToRelative(0f, -0.55f, 0.45f, -1.0f, 1f, -1.0f)
                close()
                moveTo(10.66f, 12.82f)
                lineToRelative(5.77f, 4.07f)
                curveToRelative(0.66f, 0.47f, 1.58f, -0.01f, 1.58f, -0.82f)
                lineTo(18.01f, 7.93f)
                curveToRelative(0f, -0.81f, -0.91f, -1.28f, -1.58f, -0.82f)
                lineToRelative(-5.77f, 4.07f)
                curveToRelative(-0.57f, 0.4f, -0.57f, 1.24f, 0f, 1.64f)
                close()
            }
        }.build()
        _skipPrevious = built
        return built
    }

private var _spa: ImageVector? = null

val Icons.Rounded.Spa: ImageVector
    get() {
        _spa?.let { return it }
        val built = ImageVector.Builder(
            name = "Spa",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
            autoMirror = false
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(15.49f, 9.63f)
                curveToRelative(-0.16f, -2.42f, -1.03f, -4.79f, -2.64f, -6.76f)
                curveToRelative(-0.41f, -0.5f, -1.16f, -0.5f, -1.57f, 0f)
                curveToRelative(-1.65f, 1.98f, -2.57f, 4.35f, -2.77f, 6.76f)
                curveToRelative(1.28f, 0.68f, 2.46f, 1.56f, 3.49f, 2.63f)
                curveToRelative(1.03f, -1.06f, 2.21f, -1.94f, 3.49f, -2.63f)
                close()
                moveTo(8.99f, 12.28f)
                curveToRelative(-0.14f, -0.1f, -0.3f, -0.19f, -0.45f, -0.29f)
                curveToRelative(0.15f, 0.11f, 0.31f, 0.19f, 0.45f, 0.29f)
                close()
                moveTo(15.41f, 12.03f)
                curveToRelative(-0.13f, 0.09f, -0.27f, 0.16f, -0.4f, 0.26f)
                curveToRelative(0.13f, -0.1f, 0.27f, -0.17f, 0.4f, -0.26f)
                close()
                moveTo(12.0f, 15.45f)
                curveToRelative(-1.95f, -2.97f, -5.14f, -5.03f, -8.83f, -5.39f)
                curveToRelative(-0.64f, -0.06f, -1.17f, 0.47f, -1.11f, 1.11f)
                curveToRelative(0.45f, 4.8f, 3.65f, 8.78f, 7.98f, 10.33f)
                curveToRelative(0.63f, 0.23f, 1.29f, 0.4f, 1.97f, 0.51f)
                curveToRelative(0.68f, -0.12f, 1.33f, -0.29f, 1.97f, -0.51f)
                curveToRelative(4.33f, -1.55f, 7.53f, -5.52f, 7.98f, -10.33f)
                curveToRelative(0.06f, -0.64f, -0.48f, -1.17f, -1.11f, -1.11f)
                curveToRelative(-3.71f, 0.36f, -6.9f, 2.42f, -8.85f, 5.39f)
                close()
            }
        }.build()
        _spa = built
        return built
    }

private var _speaker: ImageVector? = null

val Icons.Rounded.Speaker: ImageVector
    get() {
        _speaker?.let { return it }
        val built = ImageVector.Builder(
            name = "Speaker",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
            autoMirror = false
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(17.0f, 2f)
                lineTo(7.0f, 2f)
                curveToRelative(-1.1f, 0f, -2.0f, 0.9f, -2.0f, 2f)
                verticalLineToRelative(16.0f)
                curveToRelative(0f, 1.1f, 0.9f, 1.99f, 2f, 1.99f)
                lineTo(17.0f, 22.0f)
                curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2.0f)
                lineTo(19.0f, 4.0f)
                curveToRelative(0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                close()
                moveTo(12.0f, 4.0f)
                curveToRelative(1.1f, 0f, 2f, 0.9f, 2f, 2f)
                reflectiveCurveToRelative(-0.9f, 2f, -2.0f, 2f)
                curveToRelative(-1.11f, 0f, -2.0f, -0.9f, -2.0f, -2.0f)
                reflectiveCurveToRelative(0.89f, -2.0f, 2f, -2.0f)
                close()
                moveTo(12.0f, 20.0f)
                curveToRelative(-2.76f, 0f, -5.0f, -2.24f, -5.0f, -5.0f)
                reflectiveCurveToRelative(2.24f, -5.0f, 5.0f, -5.0f)
                reflectiveCurveToRelative(5.0f, 2.24f, 5.0f, 5.0f)
                reflectiveCurveToRelative(-2.24f, 5.0f, -5.0f, 5.0f)
                close()
                moveTo(12.0f, 12.0f)
                curveToRelative(-1.66f, 0f, -3.0f, 1.34f, -3.0f, 3.0f)
                reflectiveCurveToRelative(1.34f, 3.0f, 3.0f, 3.0f)
                reflectiveCurveToRelative(3.0f, -1.34f, 3.0f, -3.0f)
                reflectiveCurveToRelative(-1.34f, -3.0f, -3.0f, -3.0f)
                close()
            }
        }.build()
        _speaker = built
        return built
    }

private var _speed: ImageVector? = null

val Icons.Rounded.Speed: ImageVector
    get() {
        _speed?.let { return it }
        val built = ImageVector.Builder(
            name = "Speed",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
            autoMirror = false
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(19.46f, 10.0f)
                arcToRelative(1f, 1f, 0f, false, false, -0.07f, 1f)
                arcToRelative(7.55f, 7.55f, 0f, false, true, 0.52f, 1.81f)
                arcToRelative(8.0f, 8.0f, 0f, false, true, -0.69f, 4.73f)
                arcToRelative(1f, 1f, 0f, false, true, -0.89f, 0.53f)
                horizontalLineTo(5.68f)
                arcToRelative(1f, 1f, 0f, false, true, -0.89f, -0.54f)
                arcTo(8.0f, 8.0f, 0f, false, true, 13.0f, 6.06f)
                arcToRelative(7.69f, 7.69f, 0f, false, true, 2.11f, 0.56f)
                arcToRelative(1f, 1f, 0f, false, false, 1f, -0.07f)
                arcToRelative(1f, 1f, 0f, false, false, -0.17f, -1.76f)
                arcTo(10.0f, 10.0f, 0f, false, false, 3.35f, 19.0f)
                arcToRelative(2f, 2f, 0f, false, false, 1.72f, 1f)
                horizontalLineToRelative(13.85f)
                arcToRelative(2f, 2f, 0f, false, false, 1.74f, -1.0f)
                arcToRelative(10.0f, 10.0f, 0f, false, false, 0.55f, -8.89f)
                arcToRelative(1f, 1f, 0f, false, false, -1.75f, -0.11f)
                close()
            }
            path(fill = SolidColor(Color.Black)) {
                moveTo(10.59f, 12.59f)
                arcToRelative(2f, 2f, 0f, false, false, 2.83f, 2.83f)
                lineToRelative(5.66f, -8.49f)
                close()
            }
        }.build()
        _speed = built
        return built
    }

private var _surroundSound: ImageVector? = null

val Icons.Rounded.SurroundSound: ImageVector
    get() {
        _surroundSound?.let { return it }
        val built = ImageVector.Builder(
            name = "SurroundSound",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
            autoMirror = false
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(20.0f, 4.0f)
                lineTo(4.0f, 4.0f)
                curveToRelative(-1.1f, 0f, -2.0f, 0.9f, -2.0f, 2f)
                verticalLineToRelative(12.0f)
                curveToRelative(0f, 1.1f, 0.9f, 2f, 2f, 2f)
                horizontalLineToRelative(16.0f)
                curveToRelative(1.1f, 0f, 2f, -0.9f, 2f, -2.0f)
                lineTo(22.0f, 6.0f)
                curveToRelative(0f, -1.1f, -0.9f, -2.0f, -2.0f, -2.0f)
                close()
                moveTo(7.11f, 16.89f)
                curveToRelative(-0.43f, 0.43f, -1.14f, 0.39f, -1.51f, -0.09f)
                curveTo(4.53f, 15.39f, 4.0f, 13.69f, 4.0f, 12.0f)
                reflectiveCurveToRelative(0.53f, -3.38f, 1.59f, -4.8f)
                curveToRelative(0.37f, -0.48f, 1.08f, -0.53f, 1.51f, -0.1f)
                curveToRelative(0.35f, 0.35f, 0.39f, 0.9f, 0.1f, 1.29f)
                curveTo(6.4f, 9.46f, 6.0f, 10.73f, 6.0f, 12.0f)
                reflectiveCurveToRelative(0.4f, 2.53f, 1.2f, 3.6f)
                curveToRelative(0.3f, 0.39f, 0.26f, 0.94f, -0.09f, 1.29f)
                close()
                moveTo(12.0f, 16.0f)
                curveToRelative(-2.21f, 0f, -4.0f, -1.79f, -4.0f, -4.0f)
                reflectiveCurveToRelative(1.79f, -4.0f, 4.0f, -4.0f)
                reflectiveCurveToRelative(4.0f, 1.79f, 4.0f, 4.0f)
                reflectiveCurveToRelative(-1.79f, 4.0f, -4.0f, 4.0f)
                close()
                moveTo(16.9f, 16.9f)
                curveToRelative(-0.35f, -0.35f, -0.39f, -0.9f, -0.09f, -1.29f)
                curveTo(17.6f, 14.54f, 18.0f, 13.27f, 18.0f, 12.0f)
                reflectiveCurveToRelative(-0.4f, -2.53f, -1.2f, -3.6f)
                curveToRelative(-0.3f, -0.39f, -0.26f, -0.95f, 0.09f, -1.3f)
                curveToRelative(0.43f, -0.43f, 1.14f, -0.39f, 1.51f, 0.09f)
                curveToRelative(1.07f, 1.41f, 1.6f, 3.1f, 1.6f, 4.8f)
                curveToRelative(0f, 1.69f, -0.53f, 3.38f, -1.59f, 4.8f)
                curveToRelative(-0.37f, 0.49f, -1.08f, 0.54f, -1.51f, 0.11f)
                close()
                moveTo(12.0f, 10.0f)
                curveToRelative(-1.1f, 0f, -2.0f, 0.9f, -2.0f, 2f)
                reflectiveCurveToRelative(0.9f, 2f, 2f, 2f)
                reflectiveCurveToRelative(2f, -0.9f, 2f, -2.0f)
                reflectiveCurveToRelative(-0.9f, -2.0f, -2.0f, -2.0f)
                close()
            }
        }.build()
        _surroundSound = built
        return built
    }

private var _touchApp: ImageVector? = null

val Icons.Rounded.TouchApp: ImageVector
    get() {
        _touchApp?.let { return it }
        val built = ImageVector.Builder(
            name = "TouchApp",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
            autoMirror = false
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(8.79f, 9.24f)
                verticalLineTo(5.5f)
                curveToRelative(0f, -1.38f, 1.12f, -2.5f, 2.5f, -2.5f)
                reflectiveCurveToRelative(2.5f, 1.12f, 2.5f, 2.5f)
                verticalLineToRelative(3.74f)
                curveToRelative(1.21f, -0.81f, 2f, -2.18f, 2f, -3.74f)
                curveToRelative(0f, -2.49f, -2.01f, -4.5f, -4.5f, -4.5f)
                reflectiveCurveToRelative(-4.5f, 2.01f, -4.5f, 4.5f)
                curveTo(6.79f, 7.06f, 7.58f, 8.43f, 8.79f, 9.24f)
                close()
                moveTo(14.29f, 11.71f)
                curveToRelative(-0.28f, -0.14f, -0.58f, -0.21f, -0.89f, -0.21f)
                horizontalLineToRelative(-0.61f)
                verticalLineToRelative(-6.0f)
                curveToRelative(0f, -0.83f, -0.67f, -1.5f, -1.5f, -1.5f)
                reflectiveCurveToRelative(-1.5f, 0.67f, -1.5f, 1.5f)
                verticalLineToRelative(10.74f)
                lineToRelative(-3.44f, -0.72f)
                curveToRelative(-0.37f, -0.08f, -0.76f, 0.04f, -1.03f, 0.31f)
                curveToRelative(-0.43f, 0.44f, -0.43f, 1.14f, 0f, 1.58f)
                lineToRelative(4.01f, 4.01f)
                curveTo(9.71f, 21.79f, 10.22f, 22.0f, 10.75f, 22.0f)
                horizontalLineToRelative(6.1f)
                curveToRelative(1f, 0f, 1.84f, -0.73f, 1.98f, -1.72f)
                lineToRelative(0.63f, -4.47f)
                curveToRelative(0.12f, -0.85f, -0.32f, -1.69f, -1.09f, -2.07f)
                lineTo(14.29f, 11.71f)
                close()
            }
        }.build()
        _touchApp = built
        return built
    }

private var _tune: ImageVector? = null

val Icons.Rounded.Tune: ImageVector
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
                moveTo(3.0f, 18.0f)
                curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
                horizontalLineToRelative(5.0f)
                verticalLineToRelative(-2.0f)
                lineTo(4.0f, 17.0f)
                curveToRelative(-0.55f, 0f, -1.0f, 0.45f, -1.0f, 1f)
                close()
                moveTo(3.0f, 6.0f)
                curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
                horizontalLineToRelative(9.0f)
                lineTo(13.0f, 5.0f)
                lineTo(4.0f, 5.0f)
                curveToRelative(-0.55f, 0f, -1.0f, 0.45f, -1.0f, 1f)
                close()
                moveTo(13.0f, 20.0f)
                verticalLineToRelative(-1.0f)
                horizontalLineToRelative(7.0f)
                curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1.0f)
                reflectiveCurveToRelative(-0.45f, -1.0f, -1.0f, -1.0f)
                horizontalLineToRelative(-7.0f)
                verticalLineToRelative(-1.0f)
                curveToRelative(0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
                reflectiveCurveToRelative(-1.0f, 0.45f, -1.0f, 1f)
                verticalLineToRelative(4.0f)
                curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
                reflectiveCurveToRelative(1f, -0.45f, 1f, -1.0f)
                close()
                moveTo(7.0f, 10.0f)
                verticalLineToRelative(1f)
                lineTo(4.0f, 11.0f)
                curveToRelative(-0.55f, 0f, -1.0f, 0.45f, -1.0f, 1f)
                reflectiveCurveToRelative(0.45f, 1f, 1f, 1f)
                horizontalLineToRelative(3.0f)
                verticalLineToRelative(1f)
                curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
                reflectiveCurveToRelative(1f, -0.45f, 1f, -1.0f)
                verticalLineToRelative(-4.0f)
                curveToRelative(0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
                reflectiveCurveToRelative(-1.0f, 0.45f, -1.0f, 1f)
                close()
                moveTo(21.0f, 12.0f)
                curveToRelative(0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
                horizontalLineToRelative(-9.0f)
                verticalLineToRelative(2f)
                horizontalLineToRelative(9.0f)
                curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1.0f)
                close()
                moveTo(16.0f, 9.0f)
                curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1.0f)
                lineTo(17.0f, 7.0f)
                horizontalLineToRelative(3.0f)
                curveToRelative(0.55f, 0f, 1f, -0.45f, 1f, -1.0f)
                reflectiveCurveToRelative(-0.45f, -1.0f, -1.0f, -1.0f)
                horizontalLineToRelative(-3.0f)
                lineTo(17.0f, 4.0f)
                curveToRelative(0f, -0.55f, -0.45f, -1.0f, -1.0f, -1.0f)
                reflectiveCurveToRelative(-1.0f, 0.45f, -1.0f, 1f)
                verticalLineToRelative(4.0f)
                curveToRelative(0f, 0.55f, 0.45f, 1f, 1f, 1f)
                close()
            }
        }.build()
        _tune = built
        return built
    }

private var _whatshot: ImageVector? = null

val Icons.Rounded.Whatshot: ImageVector
    get() {
        _whatshot?.let { return it }
        val built = ImageVector.Builder(
            name = "Whatshot",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
            autoMirror = false
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(17.09f, 4.56f)
                curveToRelative(-0.7f, -1.03f, -1.5f, -1.99f, -2.4f, -2.85f)
                curveToRelative(-0.35f, -0.34f, -0.94f, -0.02f, -0.84f, 0.46f)
                curveToRelative(0.19f, 0.94f, 0.39f, 2.18f, 0.39f, 3.29f)
                curveToRelative(0f, 2.06f, -1.35f, 3.73f, -3.41f, 3.73f)
                curveToRelative(-1.54f, 0f, -2.8f, -0.93f, -3.35f, -2.26f)
                curveToRelative(-0.1f, -0.2f, -0.14f, -0.32f, -0.2f, -0.54f)
                curveToRelative(-0.11f, -0.42f, -0.66f, -0.55f, -0.9f, -0.18f)
                curveToRelative(-0.18f, 0.27f, -0.35f, 0.54f, -0.51f, 0.83f)
                curveTo(4.68f, 9.08f, 4.0f, 11.46f, 4.0f, 14.0f)
                curveToRelative(0f, 4.42f, 3.58f, 8.0f, 8.0f, 8.0f)
                reflectiveCurveToRelative(8.0f, -3.58f, 8.0f, -8.0f)
                curveToRelative(0f, -3.49f, -1.08f, -6.73f, -2.91f, -9.44f)
                close()
                moveTo(11.71f, 19.0f)
                curveToRelative(-1.78f, 0f, -3.22f, -1.4f, -3.22f, -3.14f)
                curveToRelative(0f, -1.62f, 1.05f, -2.76f, 2.81f, -3.12f)
                curveToRelative(1.47f, -0.3f, 2.98f, -0.93f, 4.03f, -1.92f)
                curveToRelative(0.28f, -0.26f, 0.74f, -0.14f, 0.82f, 0.23f)
                curveToRelative(0.23f, 1.02f, 0.35f, 2.08f, 0.35f, 3.15f)
                curveToRelative(0.01f, 2.65f, -2.14f, 4.8f, -4.79f, 4.8f)
                close()
            }
        }.build()
        _whatshot = built
        return built
    }

