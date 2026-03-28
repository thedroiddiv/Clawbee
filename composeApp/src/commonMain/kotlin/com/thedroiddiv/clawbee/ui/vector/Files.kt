package com.thedroiddiv.clawbee.ui.vector

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

val Files: ImageVector
    get() {
        if (_Files != null) {
            return _Files!!
        }
        _Files = ImageVector.Builder(
            name = "Files",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 960f,
            viewportHeight = 960f
        ).apply {
            path(fill = SolidColor(Color(0xFFE3E3E3))) {
                moveTo(160f, 800f)
                quadToRelative(-33f, 0f, -56.5f, -23.5f)
                reflectiveQuadTo(80f, 720f)
                verticalLineToRelative(-400f)
                quadToRelative(0f, -33f, 23.5f, -56.5f)
                reflectiveQuadTo(160f, 240f)
                horizontalLineToRelative(240f)
                lineToRelative(80f, -80f)
                horizontalLineToRelative(320f)
                quadToRelative(33f, 0f, 56.5f, 23.5f)
                reflectiveQuadTo(880f, 240f)
                verticalLineToRelative(480f)
                quadToRelative(0f, 33f, -23.5f, 56.5f)
                reflectiveQuadTo(800f, 800f)
                lineTo(160f, 800f)
                close()
                moveTo(233f, 520f)
                horizontalLineToRelative(207f)
                verticalLineToRelative(-207f)
                lineTo(233f, 520f)
                close()
                moveTo(160f, 480f)
                lineTo(320f, 320f)
                lineTo(160f, 320f)
                verticalLineToRelative(160f)
                close()
                moveTo(160f, 600f)
                verticalLineToRelative(120f)
                horizontalLineToRelative(640f)
                verticalLineToRelative(-480f)
                lineTo(520f, 240f)
                verticalLineToRelative(280f)
                quadToRelative(0f, 33f, -23.5f, 56.5f)
                reflectiveQuadTo(440f, 600f)
                lineTo(160f, 600f)
                close()
                moveTo(440f, 440f)
                close()
            }
        }.build()

        return _Files!!
    }

@Suppress("ObjectPropertyName")
private var _Files: ImageVector? = null
