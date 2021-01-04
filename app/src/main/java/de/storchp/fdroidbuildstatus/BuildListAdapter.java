package de.storchp.fdroidbuildstatus;

import android.app.Activity;
import android.graphics.drawable.Drawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Filter;
import android.widget.Filterable;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.drawable.DrawableCompat;

import java.util.ArrayList;
import java.util.List;

import de.storchp.fdroidbuildstatus.databinding.ItemBuildBinding;
import de.storchp.fdroidbuildstatus.model.BuildItem;

public class BuildListAdapter extends BaseAdapter implements Filterable {
    private final Activity context;
    private final Object lock = new Object();
    private final List<BuildItem> originalBuildItems;
    private List<BuildItem> buildItems;
    private ArrayFilter filter;

    public BuildListAdapter(final Activity context, final List<BuildItem> buildItems) {
        super();
        this.originalBuildItems = buildItems;
        this.buildItems = new ArrayList<>(buildItems);
        this.context = context;
    }

    public BuildItem getItemForPosition(int position) {
        if (buildItems == null) {
            return null;
        }

        return buildItems.get(position);
    }

    public int getCount() {
        return buildItems != null ? buildItems.size() : 0;
    }

    public Object getItem(int position) {
        return position;
    }

    public long getItemId(int position) {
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
        binding.appName.setText(item.getAutoName());
        binding.appPackage.setText(item.getId());
        binding.appVersion.setText(item.getFullVersion());
        final Drawable unwrappedDrawable = ContextCompat.getDrawable(context, item.getStatusIcon());
        final Drawable wrappedDrawable = DrawableCompat.wrap(unwrappedDrawable);
        DrawableCompat.setTint(wrappedDrawable, binding.appName.getCurrentTextColor());
        binding.statusIcon.setImageDrawable(wrappedDrawable);

        return rowView;
    }

    public Filter getFilter() {
        if (filter == null) {
            filter = new ArrayFilter();
        }
        return filter;
    }

    /**
     * An array filters constrains the content of the array adapter with a prefix. Each
     * item that does not start with the supplied prefix is removed from the list.
     */
    private class ArrayFilter extends Filter {
        @Override
        protected FilterResults performFiltering(final CharSequence search) {
            final FilterResults results = new FilterResults();

            if (search == null || search.length() == 0) {
                synchronized (lock) {
                    final List<BuildItem> list = new ArrayList<>(originalBuildItems);
                    results.values = list;
                    results.count = list.size();
                }
            } else {
                final String searchString = search.toString().toLowerCase();
                final List<BuildItem> newValues = new ArrayList<>(originalBuildItems.size());

                for (final BuildItem item : originalBuildItems) {
                    if ((item.getAutoName() != null && item.getAutoName().toLowerCase().contains(searchString))
                        || (item.getId() != null && item.getId().toLowerCase().contains(searchString))) {
                        newValues.add(item);
                    }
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

}