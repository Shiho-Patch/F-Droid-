package de.storchp.fdroidbuildstatus.adapter.fdroid;

import static de.storchp.fdroidbuildstatus.utils.FormatUtils.getNameFromSource;

import android.text.TextUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class Index {

    List<App> apps = new ArrayList<>();

    @Value
    @Builder
    public static class App {
        String name;
        String packageName;
        String sourceCode;
        @Builder.Default
        Map<String, LocalizedName> localized = new HashMap<>();

        public String getAppName() {
            if (!TextUtils.isEmpty(name)) {
                return name;
            }
            return localized.entrySet().stream()
                    .filter(e -> !TextUtils.isEmpty(e.getValue().getName()))
                    .filter(e -> e.getKey().startsWith("en"))
                    .map(e -> e.getValue().getName())
                    .findFirst()
                    .orElseGet(() -> localized.values().stream()
                            .map(LocalizedName::getName)
                            .filter(n -> !TextUtils.isEmpty(n))
                            .findAny()
                            .orElseGet(() -> getNameFromSource(getSourceCode())));
        }
    }

    @Value
    @Builder
    public static class LocalizedName {
        String name;
    }

}
