package de.storchp.fdroidbuildstatus.api;

import static de.storchp.fdroidbuildstatus.utils.FormatUtils.getNameFromSource;

import android.text.TextUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Index {

    private final List<App> apps = new ArrayList<>();

    public List<App> getApps() {
        return apps;
    }

    public static class App {
        private String name;
        private String packageName;
        private String sourceCode;
        private final Map<String, LocalizedName> localized = new HashMap<>();

        public String getName() {
            return name;
        }

        public void setName(final String name) {
            this.name = name;
        }

        public String getPackageName() {
            return packageName;
        }

        public String getSourceCode() {
            return sourceCode;
        }

        public Map<String, LocalizedName> getLocalized() {
            return localized;
        }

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

    public static class LocalizedName {
        private String name;

        public String getName() {
            return name;
        }

        public void setName(final String name) {
            this.name = name;
        }
    }
}
