package de.storchp.fdroidbuildstatus.model;

import static org.assertj.core.api.Assertions.assertThat;

import android.content.Context;

import androidx.test.core.app.ApplicationProvider;

import org.junit.jupiter.api.Test;

public class AppBuildAndroidTest {

    private final Context context = ApplicationProvider.getApplicationContext();

    @Test
    public void getFullVersion() {
        var appBuild = AppBuild.builder()
                .status(BuildStatus.SUCCESS)
                .version("1.2.3")
                .versionCode("123")
                .build();
        assertThat(appBuild.getFullVersion(context)).isEqualTo(context.getString(BuildStatus.SUCCESS.getVersionPrefixResId()) + "123 - 1.2.3");
    }

}