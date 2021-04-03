package de.storchp.fdroidbuildstatus;

import android.app.Activity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Filter;
import android.widget.Filterable;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import de.storchp.fdroidbuildstatus.databinding.ItemBuildBinding;
import de.storchp.fdroidbuildstatus.model.App;
import de.storchp.fdroidbuildstatus.model.BuildItem;
import de.storchp.fdroidbuildstatus.model.BuildRun;
import de.storchp.fdroidbuildstatus.model.BuildRunType;
import de.storchp.fdroidbuildstatus.model.FailedBuildItem;
import de.storchp.fdroidbuildstatus.model.NotFoundBuildItem;
import de.storchp.fdroidbuildstatus.utils.DrawableUtils;

public class BuildListAdapter extends BaseAdapter implements Filterable {
    private final Activity context;
    private final Object lock = new Object();
    private final BuildRun buildRun;
    private List<BuildItem> buildItems;
    private ArrayFilter filter;

    public BuildListAdapter(final Activity context, final BuildRun buildRun) {
        super();
        this.buildRun = buildRun;
        this.buildItems = buildRun.getAllBuilds(true);
        this.context = context;
        sort();
    }

    public BuildItem getItemForPosition(final int position) {
        if (buildItems == null) {
            return null;
        }

        return buildItems.get(position);
    }

    public int getCount() {
        return buildItems != null ? buildItems.size() : 0;
    }

    public Object getItem(final int position) {
        return position;
    }

    public long getItemId(final int position) {
        return position;
    }

    @Override
    public View getView(final int position, final View convertView, @NonNull final ViewGroup parent) {
        View rowView = convertView;
        // reuse views
        final ItemBuildBinding binding;
        if (rowView == null) {
            final LayoutInflater inflater = context.getLayoutInflater();
            binding = ItemBuildBinding.inflate(inflater, parent, false);
            rowView = binding.getRoot();
            rowView.setTag(binding);
        } else {
            binding = (ItemBuildBinding) rowView.getTag();
        }

        final BuildItem item = buildItems.get(position);
        binding.appName.setText(item.getAppName());
        binding.appPackage.setText(item.getId());
        binding.appVersion.setText(item.getFullVersion(context));
        DrawableUtils.setIconWithTint(context, binding.statusIcon, item.getStatus().getIconRes(), binding.appName.getCurrentTextColor());
        DrawableUtils.setIconWithTint(context, binding.disabledIcon, R.drawable.ic_disabled_by_default_black_24dp, binding.appName.getCurrentTextColor());
        DrawableUtils.setIconWithTint(context, binding.needsUpdateIcon, R.drawable.ic_upgrade_black_24dp, binding.appName.getCurrentTextColor());
        DrawableUtils.setIconWithTint(context, binding.favouriteIcon, item.getFavouriteIcon(), binding.appName.getCurrentTextColor());
        if (item.getBuildRunType().isUpdateable()) {
            DrawableUtils.setIconWithTint(context, binding.buildRunType, item.getBuildRunType().getIconRes(), binding.appName.getCurrentTextColor());
        } else {
            binding.buildRunType.setImageDrawable(null);
        }
        binding.disabledIcon.setVisibility(item.isDisabled() ? View.VISIBLE : View.GONE);
        binding.needsUpdateIcon.setVisibility(item.isNeedsUpdate() ? View.VISIBLE : View.GONE);

        return rowView;
    }

    public Filter getFilter() {
        if (filter == null) {
            filter = new ArrayFilter();
        }
        return filter;
    }

    public void merge(final Map<String, App> apps, final boolean showFavouritesWithoutBuildStatus) {
        buildRun.merge(apps, showFavouritesWithoutBuildStatus);
        getFilter().filter(lastSearch);
    }

    private CharSequence lastSearch;

    /**
     * An array filters constrains the content of the array adapter with a prefix. Each
     * item that does not start with the supplied prefix is removed from the list.
     */
    private class ArrayFilter extends Filter {
        @Override
        protected FilterResults performFiltering(final CharSequence search) {
            lastSearch = search;
            final FilterResults results = new FilterResults();

            final List<BuildItem> allBuilds = buildRun.getAllBuilds(true);
            if (search == null || search.length() == 0) {
                synchronized (lock) {
                    final List<BuildItem> list = new ArrayList<>(allBuilds);
                    results.values = list;
                    results.count = list.size();
                }
            } else {
                final String searchString = search.toString().toLowerCase();
                final List<BuildItem> newValues = new ArrayList<>(allBuilds.size());

                for (final BuildItem item : allBuilds) {
                    if ((item.getAppName().toLowerCase().contains(searchString))
                        || (item.getId() != null && item.getId().toLowerCase().contains(searchString))) {
                        newValues.add(item);
                    }
                }

                if (newValues.isEmpty()) {
                    newValues.add(new NotFoundBuildItem(search.toString(), context.getString(R.string.not_found_build_item_name)));
                }

                results.values = newValues;
                results.count = newValues.size();
            }

            return results;
        }

        @Override
        protected void publishResults(final CharSequence constraint, final FilterResults results) {
            //noinspection unchecked
            buildItems = (List<BuildItem>) results.values;
            if (results.count > 0) {
                notifyDataSetChanged();
            } else {
                notifyDataSetInvalidated();
            }
        }
    }

    @Override
    public void notifyDataSetChanged() {
        sort();
        super.notifyDataSetChanged();
    }

    /**
     * Sort favourites over running build over failed build
     */
    private void sort() {
        Collections.sort(buildItems, (o1, o2) -> {
            final boolean fav1 = o1.isFavourite();
            final boolean fav2 = o2.isFavourite();

            if (fav1 && !fav2) {
                return -1;
            } else if (fav2 && !fav1) {
                return 1;
            }

            if (o1.getBuildRunType() == BuildRunType.RUNNING && o2.getBuildRunType() != BuildRunType.RUNNING) {
                return -1;
            } else if (o2.getBuildRunType() == BuildRunType.RUNNING && o1.getBuildRunType() != BuildRunType.RUNNING) {
                return 1;
            }

            if (o1 instanceof FailedBuildItem && !(o2 instanceof FailedBuildItem)) {
                return -1;
            } else if (o2 instanceof FailedBuildItem && !(o1 instanceof FailedBuildItem)) {
                return 1;
            }
            return 0;
        });
    }

}