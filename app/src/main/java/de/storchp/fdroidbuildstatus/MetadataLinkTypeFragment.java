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

import de.storchp.fdroidbuildstatus.model.MetadataLinkType;
import de.storchp.fdroidbuildstatus.utils.DrawableUtils;
import de.storchp.fdroidbuildstatus.utils.PreferenceUtils;

public class MetadataLinkTypeFragment extends DialogFragment {

    public static final String METADATA_LINK_TYPE_REQUEST = "metadataLinkTypeRequest";
    public static final String METADATA_LINK_TYPE_RESULT = "metadataLinkTypeResult";

    @NonNull
    @Override
    public Dialog onCreateDialog(final Bundle savedInstanceState) {
        final FragmentActivity fragmentActivity = requireActivity();
        final LayoutInflater inflater = requireActivity().getLayoutInflater();

        final AlertDialog.Builder builder = new AlertDialog.Builder(fragmentActivity);
        final View view = inflater.inflate(R.layout.dialog_metadata_link_type, null);
        final CheckBox always = view.findViewById(R.id.always);
        final ImageButton yaml = view.findViewById(R.id.yaml);
        yaml.setOnClickListener(view1 -> sendResult(fragmentActivity, always, MetadataLinkType.YAML));
        yaml.setImageDrawable(DrawableUtils.getTintedDrawable(fragmentActivity, R.drawable.ic_yaml, always.getCurrentTextColor()));
        final ImageButton gitlab = view.findViewById(R.id.gitlab);
        gitlab.setOnClickListener(view1 -> sendResult(fragmentActivity, always, MetadataLinkType.GITLAB));
        gitlab.setImageDrawable(DrawableUtils.getTintedDrawable(fragmentActivity, R.drawable.ic_gitlab, always.getCurrentTextColor()));

        builder.setView(view);
        builder.setIcon(R.mipmap.ic_launcher)
                .setTitle(R.string.metadata_link_type);
        return builder.create();
    }

    private void sendResult(final FragmentActivity fragmentActivity, final CheckBox always, final MetadataLinkType metadataLinkType) {
        if (always.isChecked()) {
            PreferenceUtils.setMetadataLinkType(fragmentActivity, metadataLinkType);
        }
        final Bundle result = new Bundle();
        result.putString(METADATA_LINK_TYPE_RESULT, metadataLinkType.name());
        getParentFragmentManager().setFragmentResult(METADATA_LINK_TYPE_REQUEST, result);
        dismiss();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
    }

}
