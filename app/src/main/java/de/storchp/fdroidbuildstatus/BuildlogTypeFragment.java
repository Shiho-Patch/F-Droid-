package de.storchp.fdroidbuildstatus;

import android.app.Dialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.CheckBox;
import android.widget.ImageButton;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.FragmentActivity;

import de.storchp.fdroidbuildstatus.model.BuildlogType;
import de.storchp.fdroidbuildstatus.model.MetadataLinkType;
import de.storchp.fdroidbuildstatus.utils.DrawableUtils;
import de.storchp.fdroidbuildstatus.utils.PreferenceUtils;

public class BuildlogTypeFragment extends DialogFragment {

    public static final String BUILDLOG_TYPE_REQUEST = "buildlogTypeRequest";
    public static final String BUILDLOG_TYPE_RESULT = "buildlogTypeResult";

    @NonNull
    @Override
    public Dialog onCreateDialog(final Bundle savedInstanceState) {
        final FragmentActivity fragmentActivity = requireActivity();
        final LayoutInflater inflater = requireActivity().getLayoutInflater();

        final AlertDialog.Builder builder = new AlertDialog.Builder(fragmentActivity);
        final View view = inflater.inflate(R.layout.dialog_buildlog_type, null);
        final CheckBox always = view.findViewById(R.id.always);
        final ImageButton log = view.findViewById(R.id.log);
        log.setOnClickListener(view1 -> sendResult(fragmentActivity, always, BuildlogType.LOG));
        log.setImageDrawable(DrawableUtils.getTintedDrawable(fragmentActivity, R.drawable.ic_log, always.getCurrentTextColor()));
        final ImageButton gz = view.findViewById(R.id.gz);
        gz.setOnClickListener(view1 -> sendResult(fragmentActivity, always, BuildlogType.GZ));
        gz.setImageDrawable(DrawableUtils.getTintedDrawable(fragmentActivity, R.drawable.ic_gz, always.getCurrentTextColor()));

        builder.setView(view);
        builder.setIcon(R.mipmap.ic_launcher)
                .setTitle(R.string.buildlog_type);
        return builder.create();
    }

    private void sendResult(final FragmentActivity fragmentActivity, final CheckBox always, final BuildlogType buildlogType) {
        if (always.isChecked()) {
            PreferenceUtils.setBuildlogType(fragmentActivity, buildlogType);
        }
        final Bundle result = new Bundle();
        result.putString(BUILDLOG_TYPE_RESULT, buildlogType.name());
        getParentFragmentManager().setFragmentResult(BUILDLOG_TYPE_REQUEST, result);
        dismiss();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
    }

}
