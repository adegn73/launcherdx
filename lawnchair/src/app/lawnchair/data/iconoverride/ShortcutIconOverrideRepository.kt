package app.lawnchair.data.iconoverride

import android.content.Context
import app.lawnchair.data.AppDatabase
import app.lawnchair.icons.picker.CustomIconStore
import app.lawnchair.icons.picker.IconPickerItem
import app.lawnchair.icons.picker.IconType
import com.android.launcher3.LauncherAppState
import com.android.launcher3.dagger.ApplicationContext
import com.android.launcher3.dagger.LauncherAppComponent
import com.android.launcher3.dagger.LauncherAppSingleton
import com.android.launcher3.util.ComponentKey
import com.android.launcher3.util.DaggerSingletonObject
import com.android.launcher3.util.SafeCloseable
import java.util.concurrent.ConcurrentLinkedQueue
import javax.inject.Inject
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.plus
import kotlinx.coroutines.runBlocking

/**
 * Per-shortcut icon override repository — see [ShortcutIconOverride] for why
 * this is a separate table/repo from [IconOverrideRepository].
 *
 * Refreshing uses [com.android.launcher3.LauncherModel.onAppIconChanged],
 * NOT `onPackageIconsUpdated` — the latter (`CacheDataUpdatedTask`) only
 * refreshes `ITEM_TYPE_APPLICATION` items and never touches shortcut icons.
 */
@LauncherAppSingleton
class ShortcutIconOverrideRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) : SafeCloseable {

    private val scope = MainScope() + CoroutineName("ShortcutIconOverrideRepository")
    private val dao = AppDatabase.INSTANCE.get(context).shortcutIconOverrideDao()

    @Volatile
    private var _overridesMap = mapOf<ComponentKey, IconPickerItem>()
    val overridesMap get() = _overridesMap

    /** True once the first snapshot from the database has been received into [overridesMap]. */
    @Volatile
    private var loaded = false

    /**
     * For callers that already run on a background thread and can't tolerate a stale answer
     * (e.g. the workspace loader reading a legacy shortcut's icon): falls back to asking the
     * database directly when the first snapshot hasn't arrived yet.
     */
    fun getOverrideBlocking(target: ComponentKey): IconPickerItem? {
        if (loaded) return _overridesMap[target]
        return runBlocking { dao.observeTarget(target).first() }?.iconPickerItem
    }

    private val updateQueue = ConcurrentLinkedQueue<ComponentKey>()

    init {
        scope.launch {
            dao.observeAll()
                .collect { overrides ->
                    val newMap = overrides.associateBy(
                        keySelector = { it.target },
                        valueTransform = { it.iconPickerItem },
                    )
                    val oldMap = _overridesMap
                    _overridesMap = newMap
                    val isFirstSnapshot = !loaded
                    loaded = true
                    // updateQueue only ever gets entries this process itself wrote via
                    // setOverride/deleteOverride - on a fresh start, overrides persisted from a
                    // previous session arrive here first, with nothing queued for them, and the
                    // icon cache can query (and cache the non-overridden icon) before this first
                    // emission lands at all. Diffing against the previous snapshot catches both
                    // that startup race and this emission's own writes.
                    (oldMap.keys + newMap.keys).forEach { key ->
                        // Legacy shortcuts are read straight from the database by the workspace
                        // loader (getOverrideBlocking), so the first snapshot never needs them
                        // refreshed - doing so would reload the whole home screen on every start.
                        if (isFirstSnapshot && LegacyShortcutKey.isLegacy(key)) return@forEach
                        if (oldMap[key] != newMap[key]) updateQueue.offer(key)
                    }
                    drainUpdateQueue()
                }
        }
    }

    suspend fun setOverride(target: ComponentKey, item: IconPickerItem) {
        val previous = _overridesMap[target]
        dao.insert(ShortcutIconOverride(target, item))
        // Keep the in-memory map in sync before any icon reload — the Room Flow update is
        // async and can race with the refresh below, leaving a stale icon cached.
        _overridesMap = _overridesMap + (target to item)
        updateQueue.offer(target)
        // Don't wait for the Flow above to notice this write - it can race with the offer just
        // above and only pick the target up on some later, unrelated emission.
        drainUpdateQueue()
        deleteCustomIconFileIfOrphaned(previous, item)
    }

    suspend fun deleteOverride(target: ComponentKey) {
        val previous = _overridesMap[target]
        dao.delete(target)
        _overridesMap = _overridesMap - target
        updateQueue.offer(target)
        drainUpdateQueue()
        deleteCustomIconFileIfOrphaned(previous, null)
    }

    private fun drainUpdateQueue() {
        var needsLegacyReload = false
        while (updateQueue.isNotEmpty()) {
            val target = updateQueue.poll() ?: continue
            if (LegacyShortcutKey.isLegacy(target)) {
                needsLegacyReload = true
                continue
            }
            // onAppIconChanged is @WorkerThread (blocking ShortcutManager query) - this whole
            // repository otherwise runs on MainScope, so this needs its own IO dispatch.
            scope.launch(Dispatchers.IO) { refreshShortcutIcon(target) }
        }
        // Legacy shortcut icons are loaded from the workspace database rather than the icon
        // cache, so there is no targeted refresh for them - reload the home screen once.
        if (needsLegacyReload) {
            scope.launch(Dispatchers.IO) { LauncherAppState.getInstance(context).model.reloadIfActive() }
        }
    }

    /** Deletes [previous]'s backing file once it's no longer referenced by [replacement]. */
    private fun deleteCustomIconFileIfOrphaned(previous: IconPickerItem?, replacement: IconPickerItem?) {
        if (previous?.type == IconType.Custom && previous.drawableName != replacement?.drawableName) {
            CustomIconStore.deleteIcon(context, previous.drawableName)
        }
    }

    fun observeTarget(target: ComponentKey) = dao.observeTarget(target)

    fun observeCount() = dao.observeCount()

    /**
     * Returns a persistable fingerprint of this shortcut's icon override, for
     * folding into the icon cache's freshness identifier so clearing an
     * override actually invalidates the cached entry.
     */
    fun getShortcutOverrideState(target: ComponentKey): String {
        val item = overridesMap[target] ?: return ""
        return "${item.packPackageName}/${item.drawableName}/${item.type}"
    }

    suspend fun deleteAll() {
        dao.deleteAll()
        _overridesMap = emptyMap()
        LauncherAppState.getInstance(context).model.reloadIfActive()
    }

    private fun refreshShortcutIcon(target: ComponentKey) {
        val model = LauncherAppState.INSTANCE.get(context).model
        model.onAppIconChanged(target.componentName.packageName, target.user)
    }

    override fun close() {
        scope.cancel()
    }

    companion object {
        @JvmField
        val INSTANCE = DaggerSingletonObject(LauncherAppComponent::getShortcutIconOverrideRepository)
    }
}
