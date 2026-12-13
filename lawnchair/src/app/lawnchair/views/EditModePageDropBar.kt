package app.lawnchair.views

import android.app.AlertDialog
import android.content.Context
import android.graphics.Rect
import android.util.AttributeSet
import android.view.View
import android.widget.LinearLayout
import com.android.app.animation.Interpolators
import com.android.launcher3.Launcher
import com.android.launcher3.LauncherPrefs
import com.android.launcher3.R
import com.android.launcher3.Utilities
import com.android.launcher3.Workspace
import com.android.launcher3.util.OnboardingPrefs
import com.android.launcher3.views.ArrowTipView

/**
 * Bar at the bottom of "Edit home screen". It is only visible while a page is being dragged and
 * offers two drop targets: set the page as the default home page, or delete it.
 */
class EditModePageDropBar @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : LinearLayout(context, attrs) {

    enum class Target { NONE, DEFAULT, DELETE }

    private var defaultTarget: View? = null
    private var deleteTarget: View? = null
    private var hovered = Target.NONE
    private var educationTip: ArrowTipView? = null
    private val showEducationTipRunnable = Runnable { showEducationTipIfNeeded() }
    private val rect = Rect()
    private val hitSlop = (24 * resources.displayMetrics.density).toInt()

    override fun onFinishInflate() {
        super.onFinishInflate()
        defaultTarget = findViewById(R.id.edit_mode_drop_default)
        deleteTarget = findViewById(R.id.edit_mode_drop_delete)
    }

    /** Fades the bar in while a page is lifted. [canDelete] is false for the last page / locked home screen. */
    fun showForPageDrag(canDelete: Boolean) {
        dismissEducationTip()
        animate().cancel()
        setHover(Target.NONE)
        deleteTarget?.visibility = if (canDelete) VISIBLE else GONE
        val offset = stripSlideOffset()
        visibility = VISIBLE
        alpha = 0f
        translationY = offset
        animate()
            .alpha(1f)
            .translationY(0f)
            .setDuration(160)
            .setInterpolator(Interpolators.DECELERATE_2)
            .start()
    }

    fun hideAfterPageDrag() {
        animate().cancel()
        setHover(Target.NONE)
        val offset = stripSlideOffset()
        animate()
            .alpha(0f)
            .translationY(offset)
            .setDuration(140)
            .setInterpolator(Interpolators.ACCELERATE)
            .withEndAction { applyHiddenState() }
            .start()
    }

    /** Leaving edit mode: no animation needed, the bar is already hidden unless a drag was cut short. */
    fun hideImmediately() {
        dismissEducationTip()
        animate().cancel()
        setHover(Target.NONE)
        applyHiddenState()
    }

    private fun applyHiddenState() {
        // INVISIBLE (not GONE) so the bar keeps its bounds for anchoring the education tip.
        visibility = INVISIBLE
        alpha = 1f
        translationY = 0f
    }

    private fun stripSlideOffset(): Float =
        if (height > 0) height.toFloat() else resources.getDimension(R.dimen.edit_mode_page_strip_height)

    /** Which target is under the finger (raw screen coordinates), with a forgiving hit area. */
    fun targetAt(rawX: Float, rawY: Float): Target {
        if (visibility != VISIBLE) return Target.NONE
        for ((view, target) in listOf(defaultTarget to Target.DEFAULT, deleteTarget to Target.DELETE)) {
            if (view == null || view.visibility != VISIBLE) continue
            val loc = IntArray(2)
            view.getLocationOnScreen(loc)
            rect.set(loc[0], loc[1], loc[0] + view.width, loc[1] + view.height)
            rect.inset(-hitSlop, -hitSlop)
            if (rect.contains(rawX.toInt(), rawY.toInt())) return target
        }
        return Target.NONE
    }

    fun setHover(target: Target) {
        if (hovered == target) return
        hovered = target
        defaultTarget?.isSelected = target == Target.DEFAULT
        deleteTarget?.isSelected = target == Target.DELETE
    }

    /** Asks for confirmation (unless the page is empty) and then deletes the page. */
    fun confirmDeletePage(workspace: Workspace<*>, position: Int) {
        if (!workspace.canDeleteReorderablePageGroup(position)) {
            return
        }
        val (icons, folders, folderApps, widgets) = workspace.getReorderablePageGroupContents(position).toList()
        if (icons + folders + widgets == 0) {
            workspace.deleteReorderablePageGroup(position)
            return
        }
        val parts = buildList {
            if (icons > 0) add(resources.getQuantityString(R.plurals.edit_mode_page_delete_icons, icons, icons))
            if (folders > 0) add(resources.getQuantityString(R.plurals.edit_mode_page_delete_folders, folders, folders, folderApps))
            if (widgets > 0) add(resources.getQuantityString(R.plurals.edit_mode_page_delete_widgets, widgets, widgets))
        }
        AlertDialog.Builder(context)
            .setTitle(resources.getString(R.string.edit_mode_page_delete_title, position + 1))
            .setMessage(resources.getString(R.string.edit_mode_page_delete_message, parts.joinToString(", ")))
            .setNegativeButton(R.string.edit_mode_page_delete_cancel, null)
            .setPositiveButton(R.string.edit_mode_page_delete_confirm) { _, _ ->
                workspace.deleteReorderablePageGroup(position)
            }
            .show()
    }

    fun maybeShowEducationTip(launcher: Launcher) {
        if (OnboardingPrefs.EDIT_MODE_PAGE_STRIP_TIP_SEEN.get(launcher)) {
            return
        }
        removeCallbacks(showEducationTipRunnable)
        postDelayed(showEducationTipRunnable, 150)
    }

    fun dismissEducationTip() {
        removeCallbacks(showEducationTipRunnable)
        educationTip?.close(true)
        educationTip = null
    }

    private fun showEducationTipIfNeeded() {
        if (width == 0) {
            return
        }
        val launcher = context as? Launcher ?: return
        if (OnboardingPrefs.EDIT_MODE_PAGE_STRIP_TIP_SEEN.get(launcher)) {
            return
        }
        val bounds = Utilities.getViewBounds(this)
        val margin = resources.getDimensionPixelSize(R.dimen.edit_mode_page_strip_tip_margin)
        val tip =
            ArrowTipView(launcher, false).showAtLocation(
                resources.getString(R.string.edit_mode_page_strip_tip),
                bounds.centerX(),
                bounds.top - margin,
            ) ?: return
        educationTip = tip
        LauncherPrefs.get(launcher).put(OnboardingPrefs.EDIT_MODE_PAGE_STRIP_TIP_SEEN, true)
    }
}
