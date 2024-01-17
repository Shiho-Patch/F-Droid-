package de.storchp.fdroidbuildstatus

import android.app.Activity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.Filter
import android.widget.Filterable
import android.widget.ImageView
import de.storchp.fdroidbuildstatus.adapter.db.DbAdapter
import de.storchp.fdroidbuildstatus.databinding.ItemMainAppBinding
import de.storchp.fdroidbuildstatus.databinding.ItemMainAppbuildBinding
import de.storchp.fdroidbuildstatus.model.App
import de.storchp.fdroidbuildstatus.model.AppBuild
import de.storchp.fdroidbuildstatus.model.BuildCycle
import de.storchp.fdroidbuildstatus.utils.DrawableUtils
import de.storchp.fdroidbuildstatus.utils.PreferencesService
import java.util.Locale

class MainAppListAdapter(
    context: MainActivity,
    dbAdapter: DbAdapter,
    preferencesService: PreferencesService,
    buildCycle: BuildCycle
) :
    BaseAdapter(), Filterable {
    private val context: Activity
    private val lock = Any()
    private val allAppList: List<App>
    private val dbAdapter: DbAdapter
    private var appList: List<App>
    private var filter: ArrayFilter? = null

    init {
        allAppList = dbAdapter.loadAppBuilds(
            buildCycle,
            preferencesService.isShowFavouritesWithoutBuildStatus(),
            preferencesService.getStatusFilter()
        )
        appList = allAppList.toList()
        this.context = context
        this.dbAdapter = dbAdapter
        sort()
    }

    fun getItemForPosition(position: Int): App? {
        return if (position == 0) {
            null
        } else appList[position - 1]
    }

    override fun getCount(): Int {
        return appList.size
    }

    override fun getItem(position: Int): Any {
        return position
    }

    override fun getItemId(position: Int): Long {
        return position.toLong()
    }

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        var rowView = convertView
        val binding: ItemMainAppBinding
        val inflater = context.layoutInflater
        if (rowView == null) {
            binding = ItemMainAppBinding.inflate(inflater, parent, false)
            rowView = binding.root
            rowView.setTag(binding)
        } else {
            binding = rowView.tag as ItemMainAppBinding
        }

        val app = appList[position]
        binding.appName.text = app.name
        binding.appId.text = app.id
        DrawableUtils.setIconWithTint(
            context,
            binding.disabledIcon,
            R.drawable.ic_disabled_24dp,
            binding.appName.currentTextColor
        )
        DrawableUtils.setIconWithTint(
            context,
            binding.archivedIcon,
            R.drawable.ic_archive_24,
            binding.appName.currentTextColor
        )
        DrawableUtils.setIconWithTint(
            context,
            binding.noPackagesIcon,
            R.drawable.ic_no_packages_24,
            binding.appName.currentTextColor
        )
        DrawableUtils.setIconWithTint(
            context,
            binding.noUpdateCheckIcon,
            R.drawable.ic_no_update_check_24,
            binding.appName.currentTextColor
        )
        DrawableUtils.setIconWithTint(
            context,
            binding.needsUpdateIcon,
            R.drawable.ic_upgrade_black_24dp,
            binding.appName.currentTextColor
        )
        DrawableUtils.setIconWithTint(
            context,
            binding.favouriteIcon,
            app.favouriteIcon,
            binding.appName.currentTextColor
        )
        binding.disabledIcon.visibility = if (app.disabled) View.VISIBLE else View.GONE
        binding.archivedIcon.visibility = if (app.archived) View.VISIBLE else View.GONE
        binding.noPackagesIcon.visibility = if (app.noPackages) View.VISIBLE else View.GONE
        binding.noUpdateCheckIcon.visibility = if (app.noUpdateCheck) View.VISIBLE else View.GONE
        binding.needsUpdateIcon.visibility = if (app.needsUpdate) View.VISIBLE else View.GONE
        binding.appBuilds.removeAllViews()
        app.appBuildsByVersionCodeAndStatus
            .forEach { (_: String?, builds: List<AppBuild>) ->
                addAppBuild(
                    binding,
                    inflater,
                    builds
                )
            }
        return rowView
    }

    private fun addAppBuild(
        binding: ItemMainAppBinding,
        inflater: LayoutInflater,
        builds: List<AppBuild>
    ) {
        val bindingBuild = ItemMainAppbuildBinding.inflate(inflater, binding.appBuilds, false)
        val appBuild = builds[0]
        bindingBuild.version.text = appBuild.fullVersion
        setBuildTypIcon(
            bindingBuild.buildRunTypeRunning,
            builds,
            BuildCycle.RUNNING,
            bindingBuild.version.currentTextColor
        )
        setBuildTypIcon(
            bindingBuild.buildRunTypeFinished,
            builds,
            BuildCycle.BUILD,
            bindingBuild.version.currentTextColor
        )
        setBuildTypIcon(
            bindingBuild.buildRunTypeUpdate,
            builds,
            BuildCycle.UPDATE,
            bindingBuild.version.currentTextColor
        )
        DrawableUtils.setIconWithTint(
            context,
            bindingBuild.statusIcon,
            appBuild.status.iconRes,
            context.getColor(appBuild.status.getIconColorRes(bindingBuild.version.currentTextColor))
        )
        binding.appBuilds.addView(bindingBuild.root)
    }

    private fun setBuildTypIcon(
        bindingBuild: ImageView,
        builds: List<AppBuild>,
        buildCycle: BuildCycle,
        color: Int
    ) {
        bindingBuild.visibility = if (builds
                .any { (_, _, buildCycle1): AppBuild -> buildCycle1 === buildCycle }
        ) View.VISIBLE else View.GONE
        DrawableUtils.setIconWithTint(context, bindingBuild, buildCycle.iconRes, color)
    }

    override fun getFilter(): Filter {
        if (filter == null) {
            filter = ArrayFilter()
        }
        return filter!!
    }

    /**
     * An array filters constrains the content of the array adapter with a prefix. Each
     * item that does not start with the supplied prefix is removed from the list.
     */
    private inner class ArrayFilter : Filter() {
        override fun performFiltering(search: CharSequence): FilterResults {
            val results = FilterResults()
            if (search.isEmpty()) {
                synchronized(lock) {
                    results.values = allAppList.toList()
                    results.count = allAppList.size
                }
            } else {
                val searchString = search.toString().lowercase(Locale.getDefault())
                val newValues = buildList {
                    addAll(allAppList
                        .filter { app ->
                            if (app.name?.lowercase(Locale.getDefault())
                                    ?.contains(searchString) == true
                            ) {
                                return@filter true
                            }
                            app.id
                            app.id.lowercase(Locale.getDefault()).contains(searchString)
                        })
                    if (isEmpty()) {
                        val apps = dbAdapter.findApps(search.toString())
                        if (apps.isEmpty()) {
                            add(
                                App(
                                    search.toString(),
                                    context.getString(R.string.not_found_build_item_name)
                                )
                            )
                        } else {
                            addAll(apps)
                        }
                    }
                }
                results.values = newValues
                results.count = newValues.size
            }
            return results
        }

        override fun publishResults(constraint: CharSequence, results: FilterResults) {
            @Suppress("UNCHECKED_CAST")
            appList = results.values as List<App>
            if (results.count > 0) {
                notifyDataSetChanged()
            } else {
                notifyDataSetInvalidated()
            }
        }
    }

    override fun notifyDataSetChanged() {
        sort()
        super.notifyDataSetChanged()
    }

    /**
     * Sort favourites over running build over failed build
     */
    private fun sort() {
        appList = appList.sortedWith(
            Comparator.comparing(App::favourite)
                .thenComparing { (_, _, _, _, _, _, _, _, _, appBuilds): App -> appBuilds.size }
                .reversed().thenComparing(App::id))
    }
}