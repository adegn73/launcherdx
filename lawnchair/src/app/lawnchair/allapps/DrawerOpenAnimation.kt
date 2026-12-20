package app.lawnchair.allapps

import androidx.annotation.StringRes
import com.android.launcher3.R

/**
 * How the app drawer appears and disappears when it is opened or closed by a tap or the back
 * gesture. Dragging it with a finger always follows the finger.
 */
sealed class DrawerOpenAnimation(
    @StringRes val nameResourceId: Int,
) {
    companion object {
        fun fromString(value: String): DrawerOpenAnimation = when (value) {
            "fade_in" -> FadeIn
            else -> SlideUp
        }

        fun values() = listOf(SlideUp, FadeIn)
    }
}

object SlideUp : DrawerOpenAnimation(
    nameResourceId = R.string.drawer_open_animation_slide_up,
) {
    override fun toString() = "slide_up"
}

object FadeIn : DrawerOpenAnimation(
    nameResourceId = R.string.drawer_open_animation_fade_in,
) {
    override fun toString() = "fade_in"
}
