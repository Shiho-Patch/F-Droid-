package de.storchp.fdroidbuildstatus.model;

import static org.assertj.core.api.Assertions.assertThat;

import android.content.Context;

import androidx.test.core.app.ApplicationProvider;

import org.junit.jupiter.api.Test;

public class AppBuildAndroidTest {

    private final Context context = ApplicationProvider.getApplicationContext();

    @Test
    public void getFullVersion() {
        var appBuild = new AppBuild();
        appBuild.setStatus(BuildStatus.SUCCESS);
        appBuild.setVersion("1.2.3");
        appBuild.setVersionCode("123");
        assertThat(appBuild.getFullVersion(context)).isEqualTo(context.getString(BuildStatus.SUCCESS.getVersionPrefixResId()) + "123 - 1.2.3");
    }

}