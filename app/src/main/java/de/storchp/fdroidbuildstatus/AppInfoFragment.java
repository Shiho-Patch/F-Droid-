package de.storchp.fdroidbuildstatus;

import android.app.Dialog;
import android.os.Bundle;
import android.text.Html;
import android.text.method.LinkMovementMethod;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.FragmentActivity;

import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.Objects;

import de.storchp.fdroidbuildstatus.databinding.ActivityAboutBinding;
import de.storchp.fdroidbuildstatus.model.BuildLoadType;
import de.storchp.fdroidbuildstatus.model.BuildRun;
import de.storchp.fdroidbuildstatus.model.BuildRunType;
import de.storchp.fdroidbuildstatus.utils.FormatUtils;

public class AppInfoFragment extends DialogFragment {

    private ActivityAboutBinding binding;

    @NonNull
    @Override
    public Dialog onCreateDialog(final Bundle savedInstanceState) {
        final FragmentActivity fragmentActivity = requireActivity();
        final AlertDialog.Builder builder = new AlertDialog.Builder(fragmentActivity);
        builder.setIcon(R.mipmap.ic_launcher)
                .setTitle(R.string.app_info_title)
                .setPositiveButton(R.string.ok, null);

        binding = ActivityAboutBinding.inflate(getLayoutInflater(), null, false);

        setHtmlText(binding.aboutVersion, getString(R.string.about_version, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE));

        binding.aboutInfo.setMovementMethod(LinkMovementMethod.getInstance());
        setHtmlText(binding.aboutInfo, getString(R.string.about_info));

        final Map<BuildRunType, BuildRun> buildRuns = ((BaseApplication) fragmentActivity.getApplication()).getDbAdapter().loadBuildRuns(BuildLoadType.MERGED.getBuildRunTypes());
        final String lastUpdateBuild = getLastUpdate(buildRuns, BuildRunType.FINISHED);
        final String lastUpdateRunning = getLastUpdate(buildRuns, BuildRunType.RUNNING);
        setHtmlText(binding.aboutLastUpdate, getString(R.string.about_last_update, lastUpdateBuild, lastUpdateRunning));

        builder.setView(binding.getRoot());

        return builder.create();
    }

    private void setHtmlText(final TextView textView, final String text) {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
            textView.setText(Html.fromHtml(text, Html.FROM_HTML_MODE_COMPACT));
        } else {
            textView.setText(Html.fromHtml(text));
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    @NotNull
    private String getLastUpdate(final Map<BuildRunType, BuildRun> buildRuns, final BuildRunType runType) {
        return buildRuns.containsKey(runType) ? FormatUtils.formatShortDateTime(Objects.requireNonNull(buildRuns.get(runType)).getLastUpdated().getTime()) : "";
    }

}
