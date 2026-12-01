package app.lawnchair.data.iconoverride

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.UserHandle
import app.lawnchair.icons.iconpack.IconPackProvider
import com.android.launcher3.LauncherAppState
import com.android.launcher3.icons.BaseIconFactory.IconOptions
import com.android.launcher3.icons.BitmapInfo
import com.android.launcher3.icons.LauncherIcons
import com.android.launcher3.util.ComponentKey
import com.android.launcher3.util.Themes
import java.security.MessageDigest

/**
 * Keys for legacy shortcuts (old-style, intent-based shortcuts that carry their own icon and have
 * no shortcut id), so they can reuse [ShortcutIconOverrideRepository] and
 * [ShortcutBadgeOverrideRepository] alongside pinned shortcuts.
 *
 * The key is a [ComponentKey] whose class name is a hash of the shortcut's intent, so it survives
 * removing and re-adding the same shortcut, and cannot collide with a real shortcut id.
 */
object LegacyShortcutKey {

    private const val CLASS_PREFIX = "lc.legacy.shortcut."

    fun from(intent: Intent, user: UserHandle): ComponentKey {
        val packageName = intent.component?.packageName ?: intent.`package` ?: "lc.legacy"
        // The launcher adds launch flags to some intents after loading them, so they must not be
        // part of the identity or the key would differ between load time and menu time.
        val normalized = Intent(intent).apply {
            flags = 0
            sourceBounds = null
        }
        val digest = MessageDigest.getInstance("SHA-256").digest(normalized.toUri(0).toByteArray())
        val hash = digest.take(8).joinToString("") { "%02x".format(it) }
        return ComponentKey(ComponentName(packageName, CLASS_PREFIX + hash), user)
    }

    fun isLegacy(key: ComponentKey) = key.componentName.className.startsWith(CLASS_PREFIX)
}

/** Applies user overrides to legacy shortcuts as they are loaded onto the workspace. */
object LegacyShortcutIcons {

    /** Returns the user-picked icon for this legacy shortcut, or null if it has no override. */
    fun loadOverrideIcon(context: Context, key: ComponentKey, user: UserHandle): BitmapInfo? {
        val item = ShortcutIconOverrideRepository.INSTANCE.get(context).getOverrideBlocking(key) ?: return null
        val drawable = IconPackProvider.INSTANCE.get(context).getDrawable(
            item.toIconEntry(),
            LauncherAppState.getIDP(context).fillResIconDpi,
            user,
        ) ?: return null
        return LauncherIcons.obtain(context).use { li ->
            li.createBadgedIconBitmap(
                drawable,
                IconOptions().setExtractedColor(Themes.getColorAccent(context)),
            )
        }
    }

    fun isBadgeHidden(context: Context, key: ComponentKey): Boolean =
        ShortcutBadgeOverrideRepository.INSTANCE.get(context).isHiddenBlocking(key)
}
