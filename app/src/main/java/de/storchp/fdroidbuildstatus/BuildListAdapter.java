package de.storchp.fdroidbuildstatus;

import android.app.Activity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;

import androidx.annotation.NonNull;

import java.util.List;

import de.storchp.fdroidbuildstatus.databinding.ItemBuildBinding;
import de.storchp.fdroidbuildstatus.model.BuildItem;

public class BuildListAdapter extends ArrayAdapter<BuildItem> {
    private final Activity context;
    private final List<BuildItem> buildItems;

    public BuildListAdapter(final Activity context, final List<BuildItem> buildItems) {
        super(context, R.layout.item_build, buildItems);
        this.buildItems = buildItems;
        this.context = context;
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

        if (position % 2 == 1) {
            rowView.setBackgroundResource(R.drawable.item_list_backgroundcolor);
        } else {
            rowView.setBackgroundResource(R.drawable.item_list_backgroundcolor2);
        }

        return rowView;
    }

}