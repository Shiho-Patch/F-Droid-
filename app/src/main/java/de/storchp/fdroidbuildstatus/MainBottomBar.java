package de.storchp.fdroidbuildstatus;

import android.content.Context;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import de.storchp.fdroidbuildstatus.model.BuildRunType;
import de.storchp.fdroidbuildstatus.utils.PreferenceUtils;

public class MainBottomBar extends LinearLayout {

    private final Button toggleRunning;
    private final Button toggleFinished;
    private final Button toggleSuccess;
    private final Button toggleFailed;
    private final Button toggleFavorites;
    private OnChangeListener listener;
    private final int colorActive;
    private final int colorDisabled;

    public MainBottomBar(Context context) {
        this(context, null);
    }

    public MainBottomBar(Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public MainBottomBar(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        this(context, attrs, defStyleAttr, 0);
    }

    public MainBottomBar(Context context, AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);

        colorActive = ContextCompat.getColor(context, R.color.colorOnPrimary);
        colorDisabled = ContextCompat.getColor(context, R.color.colorPrimaryDark);

        LayoutInflater.from(context).inflate(R.layout.main_bottom_bar, this);

        toggleRunning = findViewById(R.id.toggleRunning);
        toggleRunning.setOnClickListener(this::toggleRunning);

        toggleFinished = findViewById(R.id.toggleFinished);
        toggleFinished.setOnClickListener(this::toggleFinished);

        toggleSuccess = findViewById(R.id.toggleSuccess);
        toggleSuccess.setOnClickListener(this::toggleSuccess);

        toggleFailed = findViewById(R.id.toggleFailed);
        toggleFailed.setOnClickListener(this::toggleFailed);

        toggleFavorites = findViewById(R.id.toggleFavorites);
        toggleFavorites.setOnClickListener(this::toggleFavorites);
    }

    public void init() {
        setFilterButton(toggleRunning, PreferenceUtils.getBuildLoadType(getContext()).getBuildRunTypes().contains(BuildRunType.RUNNING), R.drawable.ic_directions_run_24px, R.string.bottom_bar_running);
        setFilterButton(toggleFinished, PreferenceUtils.getBuildLoadType(getContext()).getBuildRunTypes().contains(BuildRunType.FINISHED), R.drawable.ic_history_24px, R.string.bottom_bar_finished);
        setFilterButton(toggleSuccess, PreferenceUtils.isShowSuccessfulBuilds(getContext()), R.drawable.ic_check_24px, R.string.bottom_bar_success);
        setFilterButton(toggleFailed, PreferenceUtils.isShowFailedBuilds(getContext()), R.drawable.ic_error_outline_24px, R.string.bottom_bar_failure);
        setFilterButton(toggleFavorites, PreferenceUtils.isShowFavouritesWithoutBuildStatus(getContext()), R.drawable.ic_star_24px, R.string.bottom_bar_favorite);
    }

    private void setFilterButton(Button button, boolean active, int iconRes, int textRes) {
        var color = active ? colorActive : colorDisabled;
        var drawable = ContextCompat.getDrawable(getContext(), iconRes);
        assert drawable != null;
        drawable.setTint(color);
        button.setCompoundDrawablesWithIntrinsicBounds(null, drawable, null, null);
        button.setTextColor(color);
        button.setText(textRes);
    }

    public void toggleRunning(View view) {
        var buildLoadType = PreferenceUtils.getBuildLoadType(getContext()).toggleRunning();
        PreferenceUtils.setBuildLoadType(getContext(), buildLoadType);
        var active = buildLoadType.getBuildRunTypes().contains(BuildRunType.RUNNING);
        setFilterButton(toggleRunning, active, R.drawable.ic_directions_run_24px, R.string.bottom_bar_running);
        notifyListener();
    }

    public void toggleFinished(View view) {
        var buildLoadType = PreferenceUtils.getBuildLoadType(getContext()).toggleFinished();
        PreferenceUtils.setBuildLoadType(getContext(), buildLoadType);
        var active = buildLoadType.getBuildRunTypes().contains(BuildRunType.FINISHED);
        setFilterButton(toggleFinished, active, R.drawable.ic_history_24px, R.string.bottom_bar_finished);
        notifyListener();
    }

    public void toggleSuccess(View view) {
        var active = !PreferenceUtils.isShowSuccessfulBuilds(getContext());
        PreferenceUtils.setShowSuccessfulBuilds(getContext(), active);
        setFilterButton(toggleSuccess, active, R.drawable.ic_check_24px, R.string.bottom_bar_success);
        notifyListener();
    }

    public void toggleFailed(View view) {
        var active = !PreferenceUtils.isShowFailedBuilds(getContext());
        PreferenceUtils.setShowFailedBuilds(getContext(), active);
        setFilterButton(toggleFailed, active, R.drawable.ic_error_outline_24px, R.string.bottom_bar_failure);
        notifyListener();
    }

    public void toggleFavorites(View view) {
        var active = !PreferenceUtils.isShowFavouritesWithoutBuildStatus(getContext());
        PreferenceUtils.setShowFavouritesWithoutBuildStatus(getContext(), active);
        setFilterButton(toggleFavorites, active, R.drawable.ic_star_24px, R.string.bottom_bar_favorite);
        notifyListener();
    }

    private void notifyListener() {
        if (listener != null) {
            listener.filterChanged();
        }
    }

    public void setOnChangeListener(OnChangeListener listener) {
        this.listener = listener;
    }

    public interface OnChangeListener {
        void filterChanged();
    }

}
