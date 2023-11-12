package de.storchp.fdroidbuildstatus

import android.annotation.SuppressLint
import android.app.AlertDialog
import android.app.SearchManager
import android.content.DialogInterface
import android.content.Intent
import android.graphics.drawable.InsetDrawable
import android.net.Uri
import android.os.Build.VERSION
import android.os.Build.VERSION_CODES
import android.os.Bundle
import android.os.Parcelable
import android.text.TextUtils
import android.util.Log
import android.util.TypedValue
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.AdapterView
import android.widget.AdapterView.OnItemClickListener
import android.widget.AdapterView.OnItemLongClickListener
import android.widget.CompoundButton
import android.widget.Toast
import androidx.activity.result.ActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.content.res.AppCompatResources
import androidx.appcompat.view.menu.MenuBuilder
import androidx.appcompat.widget.PopupMenu
import androidx.appcompat.widget.SearchView
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.google.android.material.chip.Chip
import dagger.hilt.android.AndroidEntryPoint
import de.storchp.fdroidbuildstatus.adapter.ApiResponse
import de.storchp.fdroidbuildstatus.adapter.db.DbAdapter
import de.storchp.fdroidbuildstatus.adapter.fdroid.BuildResult
import de.storchp.fdroidbuildstatus.adapter.fdroid.FdroidClient
import de.storchp.fdroidbuildstatus.adapter.fdroid.RunningResult
import de.storchp.fdroidbuildstatus.adapter.fdroid.UpdateResult
import de.storchp.fdroidbuildstatus.databinding.ActivityMainBinding
import de.storchp.fdroidbuildstatus.databinding.MainListHeaderBinding
import de.storchp.fdroidbuildstatus.model.App
import de.storchp.fdroidbuildstatus.model.BuildCycle
import de.storchp.fdroidbuildstatus.model.BuildRun
import de.storchp.fdroidbuildstatus.model.StatusFilter
import de.storchp.fdroidbuildstatus.monitor.MonitorJobService
import de.storchp.fdroidbuildstatus.utils.DrawableUtils
import de.storchp.fdroidbuildstatus.utils.FormatUtils
import de.storchp.fdroidbuildstatus.utils.NotificationUtils
import de.storchp.fdroidbuildstatus.utils.PreferencesService
import de.storchp.fdroidbuildstatus.utils.Time
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    @Inject
    lateinit var preferencesService: PreferencesService

    @Inject
    lateinit var dbAdapter: DbAdapter

    @Inject
    lateinit var fdroidClient: FdroidClient

    private lateinit var binding: ActivityMainBinding
    private lateinit var headerBinding: MainListHeaderBinding
    private var adapter: MainAppListAdapter? = null
    private val runningFetches = AtomicInteger(0)
    private var lastSearch: String? = null
    private var listInstanceState: Parcelable? = null

    private val detailActivityResultLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { _: ActivityResult? ->
        if (adapter != null) {
            adapter!!.notifyDataSetChanged()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(
            layoutInflater
        )
        setContentView(binding.root)
        headerBinding = MainListHeaderBinding.inflate(
            layoutInflater
        )
        binding.buildList.addHeaderView(headerBinding.root)
        binding.buildList.onItemClickListener =
            OnItemClickListener { _: AdapterView<*>?, _: View?, position: Int, _: Long ->
                val app = adapter!!.getItemForPosition(position)
                if (app != null) {
                    val detailIntent = Intent(this, DetailActivity::class.java)
                    detailIntent.putExtra(EXTRA_BUILD_ITEM_ID, app.id)
                    detailActivityResultLauncher.launch(detailIntent)
                }
            }
        binding.buildList.onItemLongClickListener =
            OnItemLongClickListener { _: AdapterView<*>?, _: View?, position: Int, _: Long ->
                val app = adapter!!.getItemForPosition(position)
                if (app != null) {
                    if (getString(R.string.not_found_build_item_name) == app.name) {
                        AlertDialog.Builder(this@MainActivity)
                            .setIcon(R.mipmap.ic_launcher)
                            .setTitle(R.string.app_name)
                            .setMessage(
                                applicationContext.getString(
                                    R.string.add_not_found_app_as_favourite,
                                    app.id
                                )
                            )
                            .setNeutralButton(android.R.string.ok) { _: DialogInterface?, _: Int ->
                                toggleFavourite(
                                    app
                                )
                            }
                            .create().show()
                    } else {
                        toggleFavourite(app)
                    }
                }
                true
            }
        NotificationUtils.cancelNewBuildNotification(this)
        if (intent != null) {
            onNewIntent(intent)
        }
        if (!preferencesService.isRepoIndexLoaded()) {
            loadIndex()
        }
        if (savedInstanceState != null) {
            listInstanceState = if (VERSION.SDK_INT >= VERSION_CODES.TIRAMISU) {
                savedInstanceState.getParcelable(LIST_INSTANCE_STATE, Parcelable::class.java)
            } else {
                @Suppress("DEPRECATION") savedInstanceState.getParcelable(LIST_INSTANCE_STATE)
            }
        }
        binding.chipCycle.setOnClickListener { v: View -> showBuildCycleMenu(v) }
        binding.chipStatus.setOnClickListener { v: View -> showBuildStatusMenu(v) }
        binding.chipFavourite.checkedIcon = DrawableUtils.getTintedDrawable(
            this,
            R.drawable.ic_favourite_24px,
            binding.chipStatus.currentTextColor
        )
        binding.pullToRefresh.setOnRefreshListener {
            refreshList()
            binding.pullToRefresh.isRefreshing = false
        }
    }

    private fun showBuildCycleMenu(v: View) {
        val popup = PopupMenu(this, v)
        popup.menuInflater.inflate(R.menu.menu_buildcycle, popup.menu)
        popup.setOnMenuItemClickListener { menuItem: MenuItem ->
            when (menuItem.itemId) {
                R.id.build_cycle_running -> {
                    preferencesService.setBuildCycleFilter(BuildCycle.RUNNING)
                }

                R.id.build_cycle_build -> {
                    preferencesService.setBuildCycleFilter(BuildCycle.BUILD)
                }

                R.id.build_cycle_update -> {
                    preferencesService.setBuildCycleFilter(BuildCycle.UPDATE)
                }

                else -> {
                    preferencesService.setBuildCycleFilter(BuildCycle.NONE)
                }
            }
            setChipCycle()
            refreshList()
            false
        }
        setPopupMenuIcons(popup)
        popup.setOnDismissListener {
            setCloseIcon(
                binding.chipCycle, R.drawable.ic_baseline_arrow_drop_up_24
            )
        }
        popup.show()
        setCloseIcon(binding.chipCycle, R.drawable.ic_baseline_arrow_drop_down_24)
    }

    private fun setCloseIcon(chip: Chip, icon: Int) {
        chip.closeIcon = AppCompatResources.getDrawable(this, icon)
    }

    private fun showBuildStatusMenu(v: View) {
        val popup = PopupMenu(this, v)
        popup.menuInflater.inflate(R.menu.menu_buildstatus, popup.menu)
        popup.setOnMenuItemClickListener { menuItem: MenuItem ->
            when (menuItem.itemId) {
                R.id.build_status_builds -> {
                    preferencesService.setStatusFilter(StatusFilter.SUCCESSFUL_BUILD)
                }

                R.id.build_status_failed -> {
                    preferencesService.setStatusFilter(StatusFilter.FAILED_BUILD)
                }

                R.id.build_status_missing -> {
                    preferencesService.setStatusFilter(StatusFilter.MISSING_BUILD)
                }

                R.id.status_disabled -> {
                    preferencesService.setStatusFilter(StatusFilter.DISABLED)
                }

                R.id.status_archived -> {
                    preferencesService.setStatusFilter(StatusFilter.ARCHIVED)
                }

                R.id.status_needs_update -> {
                    preferencesService.setStatusFilter(StatusFilter.NEEDS_UPDATE)
                }

                R.id.status_no_packages -> {
                    preferencesService.setStatusFilter(StatusFilter.NO_PACKAGES)
                }

                R.id.status_no_update_check -> {
                    preferencesService.setStatusFilter(StatusFilter.NO_UPDATE_CHECK)
                }

                else -> {
                    preferencesService.setStatusFilter(StatusFilter.NONE)
                }
            }
            setChipStatus()
            refreshList()
            false
        }
        setPopupMenuIcons(popup)
        popup.setOnDismissListener {
            setCloseIcon(
                binding.chipStatus, R.drawable.ic_baseline_arrow_drop_up_24
            )
        }
        popup.show()
        setCloseIcon(binding.chipStatus, R.drawable.ic_baseline_arrow_drop_down_24)
    }

    @SuppressLint("RestrictedApi")
    private fun setPopupMenuIcons(popup: PopupMenu) {
        try {
            val menuBuilder = popup.menu
            if (menuBuilder is MenuBuilder) {
                menuBuilder.setOptionalIconsVisible(true)
                for (item in menuBuilder.visibleItems) {
                    val iconMarginPx = TypedValue.applyDimension(
                        TypedValue.COMPLEX_UNIT_DIP,
                        0f,
                        resources.displayMetrics
                    )
                    val icon: InsetDrawable = if (VERSION.SDK_INT >= VERSION_CODES.O) {
                        InsetDrawable(item.icon, iconMarginPx, 0f, iconMarginPx, 0f)
                    } else {
                        object : InsetDrawable(
                            item.icon,
                            iconMarginPx.toInt(),
                            0,
                            iconMarginPx.toInt(),
                            0
                        ) {
                            override fun getIntrinsicWidth(): Int {
                                return (intrinsicHeight + iconMarginPx + iconMarginPx).toInt()
                            }
                        }
                    }
                    icon.setTint(resources.getColor(R.color.colorSurface, null))
                    item.icon = icon
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error setting popupMenuIcons: ", e)
        }
    }

    private fun loadIndex() {
        AlertDialog.Builder(this@MainActivity)
            .setIcon(R.mipmap.ic_launcher)
            .setTitle(R.string.app_name)
            .setMessage(R.string.load_index_question)
            .setNegativeButton(R.string.not_now) { _: DialogInterface?, _: Int ->
                preferencesService.setRepoIndexLoaded()
            }
            .setNeutralButton(R.string.download) { _: DialogInterface?, _: Int ->
                fetchIndexWithWorker()
            }
            .create()
            .show()
    }

    private fun fetchIndexWithWorker() {
        startProgress()
        val workRequest = OneTimeWorkRequestBuilder<DownloadFdroidIndexWorker>().build()
        WorkManager.getInstance(this).enqueue(workRequest)
        WorkManager.getInstance(this)
            .getWorkInfoByIdLiveData(workRequest.id)
            .observe(this) { workInfo ->
                if (workInfo.state == WorkInfo.State.SUCCEEDED) {
                    stopProgress()
                    Toast.makeText(
                        baseContext,
                        getString(
                            R.string.load_index_success,
                            workInfo.outputData.getInt("appsLoaded", 0)
                        ),
                        Toast.LENGTH_LONG
                    ).show()
                } else if (workInfo.state == WorkInfo.State.FAILED) {
                    stopProgress()
                    Toast.makeText(
                        baseContext,
                        getString(
                            R.string.load_index_failed,
                            workInfo.outputData.getString("errorMessage")
                        ),
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
    }

    override fun onResume() {
        super.onResume()
        setChipCycle()
        setChipStatus()
        val checked = preferencesService.isShowFavouritesWithoutBuildStatus()
        binding.chipFavourite.isChecked = checked
        binding.chipFavourite.setOnCheckedChangeListener { _: CompoundButton?, _: Boolean -> toggleFavouriteFilter() }
        binding.chipFavourite.setTextColor(getChipForegroundColor(checked))
        binding.chipFavourite.setChipStrokeColorResource(if (checked) R.color.colorPrimary else R.color.colorForeground)
        refreshList()
        if (listInstanceState != null) {
            binding.buildList.onRestoreInstanceState(listInstanceState)
        }
    }

    private fun getChipForegroundColor(active: Boolean): Int {
        return getColor(getChipForegroundColorRes(active))
    }

    private fun getChipForegroundColorRes(active: Boolean): Int {
        return if (active) R.color.colorOnPrimary else R.color.colorForeground
    }

    private fun setChipStatus() {
        val statusFilter = preferencesService.getStatusFilter()
        setChipColorWithIcon(binding.chipStatus, statusFilter.iconRes, statusFilter.isActive)
        binding.chipStatus.setText(statusFilter.textRes)
    }

    private fun setChipColorWithIcon(binding: Chip, iconRes: Int, active: Boolean) {
        if (iconRes != 0) {
            binding.chipIcon = DrawableUtils.getTintedDrawable(
                this,
                iconRes,
                getChipForegroundColor(active)
            )
        } else {
            binding.chipIcon = null
        }
        binding.setChipBackgroundColorResource(if (active) R.color.colorPrimary else R.color.fullTransparent)
        binding.setTextColor(getChipForegroundColor(active))
        binding.setCloseIconTintResource(getChipForegroundColorRes(active))
        binding.setChipStrokeColorResource(if (active) R.color.colorPrimary else R.color.colorForeground)
    }

    private fun setChipCycle() {
        val buildCycleFilter = preferencesService.getBuildCycleFilter()
        val cycleText: String
        when (buildCycleFilter) {
            BuildCycle.RUNNING -> {
                cycleText = getString(R.string.bottom_bar_running)
                setChipColorWithIcon(binding.chipCycle, R.drawable.ic_directions_run_24px, true)
            }

            BuildCycle.BUILD -> {
                cycleText = getString(R.string.bottom_bar_build)
                setChipColorWithIcon(binding.chipCycle, R.drawable.ic_build_24, true)
            }

            BuildCycle.UPDATE -> {
                cycleText = getString(R.string.bottom_bar_update)
                setChipColorWithIcon(binding.chipCycle, R.drawable.ic_upgrade_black_24dp, true)
            }

            else -> {
                cycleText = getString(R.string.build_cycle)
                setChipColorWithIcon(binding.chipCycle, 0, false)
            }
        }
        binding.chipCycle.text = cycleText
    }

    private fun toggleFavouriteFilter() {
        val active = !preferencesService.isShowFavouritesWithoutBuildStatus()
        preferencesService.setShowFavouritesWithoutBuildStatus(active)
        binding.chipFavourite.setTextColor(getChipForegroundColor(active))
        binding.chipFavourite.setChipStrokeColorResource(if (active) R.color.colorPrimary else R.color.colorForeground)
        refreshList()
    }

    private fun toggleFavourite(item: App) {
        item.favourite = !item.favourite
        dbAdapter.toggleFavourite(item.id)
        adapter!!.notifyDataSetChanged()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (Intent.ACTION_SEARCH == intent.action) {
            lastSearch = intent.getStringExtra(SearchManager.QUERY)
        } else if (Intent.ACTION_SEND == intent.action) {
            val text = intent.getStringExtra(Intent.EXTRA_TEXT)
            if (text != null) {
                try {
                    lastSearch = getPackageNameFromUri(Uri.parse(text))
                } catch (e: Exception) {
                    Log.e(TAG, "Error reading uri: $text")
                }
            }
        } else if (intent.data != null && Intent.ACTION_VIEW == intent.action) {
            val uri = intent.data
            if (uri!!.isHierarchical) {
                lastSearch = getPackageNameFromUri(uri)
            } else if ("fdroid.app" == uri.scheme) {
                // fdroid.app:app.id
                lastSearch = uri.schemeSpecificPart
            }
        }
        if (lastSearch != null && lastSearch!!.endsWith("/")) {
            lastSearch = lastSearch!!.substring(0, lastSearch!!.length - 1)
        }
    }

    private fun loadData(forceUpdate: Boolean) {
        if (isInProgress()) {
            return
        }
        val buildCycle = preferencesService.getBuildCycleFilter()
        val buildRuns = dbAdapter.loadBuildRuns()
        reloadList(buildCycle, buildRuns)
        if (!forceUpdate && System.currentTimeMillis() - preferencesService.getLastUpdateLoaded() < Time.ONE_HOUR) {
            return
        }
        startProgress()
        fdroidClient.getUpdate { response: ApiResponse<UpdateResult?> ->
            val result = response.value()
            if (response.status() == ApiResponse.Status.SUCCESS) {
                dbAdapter.saveUpdate(result!!, false)
                reloadList(preferencesService.getBuildCycleFilter(), null)
            } else {
                Toast.makeText(
                    baseContext,
                    getString(R.string.update_failed, response.errorMessage()),
                    Toast.LENGTH_LONG
                ).show()
            }
            stopProgress()
        }
        startProgress()
        fdroidClient.getBuild { response: ApiResponse<BuildResult?> ->
            val buildRun = response.value()
            if (response.status() == ApiResponse.Status.SUCCESS) {
                dbAdapter.saveBuildRun(buildRun, BuildCycle.BUILD)
                reloadList(buildCycle, null)
            } else {
                Toast.makeText(
                    baseContext,
                    getString(R.string.update_failed, response.errorMessage()),
                    Toast.LENGTH_LONG
                ).show()
            }
            stopProgress()
        }
        startProgress()
        fdroidClient.getRunning { response: ApiResponse<RunningResult?> ->
            if (response.status() == ApiResponse.Status.SUCCESS) {
                val result = response.value()
                if (result is BuildResult) {
                    dbAdapter.saveBuildRun(result, BuildCycle.RUNNING)
                    reloadList(preferencesService.getBuildCycleFilter(), null)
                } else if (result is UpdateResult) {
                    dbAdapter.saveUpdate(result, true)
                    reloadList(preferencesService.getBuildCycleFilter(), null)
                }
            } else {
                Toast.makeText(
                    baseContext,
                    getString(R.string.update_failed, response.errorMessage()),
                    Toast.LENGTH_LONG
                ).show()
            }
            stopProgress()
        }
        preferencesService.setLastUpdateLoadedNow()
    }

    private fun reloadList(buildCycle: BuildCycle, cachedBuildRuns: Map<BuildCycle, BuildRun>?) {
        setBuildStatusText(cachedBuildRuns ?: dbAdapter.loadBuildRuns())
        adapter = MainAppListAdapter(this@MainActivity, dbAdapter, preferencesService, buildCycle)
        binding.buildList.adapter = adapter
        if (!TextUtils.isEmpty(lastSearch)) {
            searchList(lastSearch)
        }
    }

    private fun startProgress() {
        runningFetches.incrementAndGet()
        binding.progressBar.visibility = View.VISIBLE
        binding.pullToRefresh.isEnabled = false
        binding.chipCycle.isEnabled = false
        binding.chipStatus.isEnabled = false
        binding.chipFavourite.isEnabled = false
    }

    private fun isInProgress(): Boolean {
        return runningFetches.get() > 0
    }

    private fun stopProgress() {
        if (runningFetches.decrementAndGet() == 0) {
            binding.progressBar.visibility = View.GONE
            binding.pullToRefresh.isEnabled = true
            binding.chipCycle.isEnabled = true
            binding.chipStatus.isEnabled = true
            binding.chipFavourite.isEnabled = true
        }
    }

    private fun setBuildStatusText(buildRuns: Map<BuildCycle, BuildRun>?) {
        buildRuns?.get(BuildCycle.RUNNING)?.apply {
            headerBinding.buildStatusHeadRunning.text =
                getString(R.string.build_status_head_running_command, subcommand)
            headerBinding.buildStatusStartRunning.text =
                FormatUtils.formatShortDateTime(startTimestamp)
            headerBinding.buildStatusEndRunning.text =
                if (endTimestamp > 0) FormatUtils.formatShortDateTime(
                    endTimestamp
                ) else ""
            headerBinding.buildStatusLastModifiedRunning.text =
                FormatUtils.formatShortDateTime(lastModified.time)
            headerBinding.buildStatusBuildsRunning.text = getNumberOfBuildsText()
        } ?: {
            headerBinding.buildStatusHeadRunning.setText(R.string.build_status_head_running)
            headerBinding.buildStatusStartRunning.text = ""
            headerBinding.buildStatusEndRunning.text = ""
            headerBinding.buildStatusLastModifiedRunning.text = ""
            headerBinding.buildStatusBuildsRunning.text = ""
        }

        buildRuns?.get(BuildCycle.BUILD)?.apply {
            headerBinding.buildStatusHeadBuild.setText(R.string.build_status_head_build_command)
            headerBinding.buildStatusStartBuild.text =
                FormatUtils.formatShortDateTime(startTimestamp)
            headerBinding.buildStatusEndBuild.text =
                FormatUtils.formatShortDateTime(endTimestamp)
            headerBinding.buildStatusLastModifiedBuild.text =
                FormatUtils.formatShortDateTime(lastModified.time)
            headerBinding.buildStatusBuildsBuild.text = getNumberOfBuildsText()
            if (isMaxBuildTimeReached) {
                DrawableUtils.setCompoundDrawablesRight(
                    this@MainActivity,
                    headerBinding.buildStatusEndBuild,
                    R.drawable.ic_error_outline_24px,
                    headerBinding.buildStatusEnd.currentTextColor
                )
                headerBinding.buildStatusEndBuild.compoundDrawablePadding = 5
            } else {
                headerBinding.buildStatusEndBuild.setCompoundDrawables(null, null, null, null)
            }
        } ?: {
            headerBinding.buildStatusStartBuild.text = ""
            headerBinding.buildStatusEndBuild.text = ""
            headerBinding.buildStatusEndBuild.setCompoundDrawables(null, null, null, null)
            headerBinding.buildStatusLastModifiedBuild.text = ""
            headerBinding.buildStatusBuildsBuild.text = ""
        }

        buildRuns?.get(BuildCycle.UPDATE)?.apply {
            headerBinding.buildStatusStartUpdate.text =
                FormatUtils.formatShortDateTime(startTimestamp)
            headerBinding.buildStatusEndUpdate.text =
                FormatUtils.formatShortDateTime(endTimestamp)
            headerBinding.buildStatusLastModifiedUpdate.text =
                FormatUtils.formatShortDateTime(lastModified.time)
            headerBinding.buildStatusBuildsUpdate.text = getNumberOfBuildsText()
        } ?: {
            headerBinding.buildStatusStartUpdate.text = ""
            headerBinding.buildStatusEndUpdate.text = ""
            headerBinding.buildStatusLastModifiedUpdate.text = ""
            headerBinding.buildStatusBuildsUpdate.text = ""
        }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_main, menu)
        DrawableUtils.setMenuIconTint(
            this,
            menu,
            R.id.action_search,
            com.google.android.material.R.color.design_default_color_on_primary
        )
        DrawableUtils.setMenuIconTint(
            this,
            menu,
            R.id.action_refresh,
            com.google.android.material.R.color.design_default_color_on_primary
        )
        val searchMenu = menu.findItem(R.id.action_search)
        searchMenu.setOnActionExpandListener(object : MenuItem.OnActionExpandListener {
            override fun onMenuItemActionExpand(arg0: MenuItem): Boolean {
                return true
            }

            override fun onMenuItemActionCollapse(arg0: MenuItem): Boolean {
                // fix #17
                invalidateOptionsMenu()
                return true
            }
        })
        val searchView = (searchMenu.actionView as SearchView?)!!
        searchView.setSearchableInfo(
            (getSystemService(SEARCH_SERVICE) as SearchManager).getSearchableInfo(
                componentName
            )
        )
        searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(s: String): Boolean {
                Log.d(TAG, "onQueryTextSubmit: $s")
                searchList(s)
                return false
            }

            override fun onQueryTextChange(s: String): Boolean {
                Log.d(TAG, "onQueryTextChange: $s")
                searchList(s)
                return false
            }
        })
        return true
    }

    private fun searchList(search: String?) {
        lastSearch = search?.trim { it <= ' ' }
        adapter!!.filter.filter(lastSearch)
    }

    private var settingsActivityResultLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result: ActivityResult ->
        if (result.resultCode == RESULT_OK) {
            refreshList()
            // update monitoring service after setting changes
            MonitorJobService.schedule(this@MainActivity, preferencesService)
        }
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.action_settings -> {
                settingsActivityResultLauncher.launch(Intent(this, SettingsActivity::class.java))
                return true
            }

            R.id.action_refresh -> {
                loadData(true)
                return true
            }

            R.id.action_website_build_status -> {
                val websiteBuildStatusFragment = WebsiteBuildStatusFragment()
                websiteBuildStatusFragment.show(supportFragmentManager, "WEBSITE_BUILD_STATUS")
                return true
            }

            R.id.action_legend -> {
                val legendFragment = LegendFragment()
                legendFragment.show(supportFragmentManager, "LEGEND")
                return true
            }

            R.id.action_about -> {
                val appInfoFragment = AppInfoFragment()
                appInfoFragment.show(supportFragmentManager, "APP_INFO")
                return true
            }

            R.id.action_load_index -> {
                loadIndex()
            }
        }
        return super.onOptionsItemSelected(item)
    }

    private fun refreshList() {
        loadData(false)
    }

    public override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putParcelable(LIST_INSTANCE_STATE, binding.buildList.onSaveInstanceState())
    }

    override fun onPause() {
        super.onPause()
        listInstanceState = binding.buildList.onSaveInstanceState()
    }

    companion object {
        const val EXTRA_BUILD_ITEM_ID = "EXTRA_BUILD_ITEM_ID"
        const val EXTRA_BUILD_ITEM_VERSION_CODE = "EXTRA_BUILD_ITEM_VERSION_CODE"
        private val TAG = MainActivity::class.java.simpleName
        private const val LIST_INSTANCE_STATE = "LIST_INSTANCE_STATE"
        private fun getPackageNameFromUri(uri: Uri?): String? {
            val host = uri!!.host
            val path = uri.path
            if (host == null) {
                return null
            }
            when (host) {
                "f-droid.org", "www.f-droid.org", "staging.f-droid.org" -> {
                    if (path != null && (path.startsWith("/app/") || path.startsWith("/packages/")
                                || path.matches("^/[a-z][a-z][a-zA-Z_-]*/packages/.*".toRegex()))
                    ) {
                        // http://f-droid.org/app/packageName
                        return uri.lastPathSegment
                    }
                }

                "details" -> {
                    // market://details?id=app.id
                    return uri.getQueryParameter("id")
                }
            }
            return null
        }
    }
}