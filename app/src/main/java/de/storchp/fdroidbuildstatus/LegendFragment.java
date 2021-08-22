package de.storchp.fdroidbuildstatus;

import android.app.Dialog;
import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;

import de.storchp.fdroidbuildstatus.databinding.ActivityLegendBinding;
import de.storchp.fdroidbuildstatus.databinding.ItemLegendBinding;
import de.storchp.fdroidbuildstatus.utils.DrawableUtils;

public class LegendFragment extends DialogFragment {

    private ActivityLegendBinding binding;

    @NonNull
    @Override
    public Dialog onCreateDialog(final Bundle savedInstanceState) {
        final AlertDialog.Builder builder = new AlertDialog.Builder(requireActivity());
        builder.setIcon(R.mipmap.ic_launcher)
                .setTitle(R.string.legend_title)
                .setPositiveButton(R.string.ok, null);

        binding = ActivityLegendBinding.inflate(getLayoutInflater(), null, false);
        final LegendAdapter adapter = new LegendAdapter(
                getContext(), getResources().getStringArray(R.array.icons), getResources().getStringArray(R.array.icon_labels));
        binding.iconsList.setAdapter(adapter);
        builder.setView(binding.getRoot());

        return builder.create();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    public static class LegendAdapter extends BaseAdapter {

        private final String[] icons;
        private final String[] labels;
        private final Context context;

        public LegendAdapter(final Context context, final String[] icons, final String[] labels) {
            super();
            this.icons = icons;
            this.labels = labels;
            this.context = context;
        }

        @Override
        public int getCount() {
            return icons.length;
        }

        @Override
        public Object getItem(final int position) {
            return icons[position];
        }

        @Override
        public long getItemId(final int position) {
            return position;
        }

        @Override
        public View getView(final int position, final View convertView, final ViewGroup parent) {
            View rowView = convertView;
            // reuse views
            final ItemLegendBinding binding;
            if (rowView == null) {
                binding = ItemLegendBinding.inflate(LayoutInflater.from(context), parent, false);
                rowView = binding.getRoot();
                rowView.setTag(binding);
            } else {
                binding = (ItemLegendBinding) rowView.getTag();
            }

            binding.legendItem.setText(labels[position]);
            final int drawableResourceId = context.getResources().getIdentifier(icons[position], "drawable", context.getPackageName());
            DrawableUtils.setCompoundDrawablesLeft(context, binding.legendItem, drawableResourceId, binding.legendItem.getCurrentTextColor());

            return rowView;
        }

    }

}
