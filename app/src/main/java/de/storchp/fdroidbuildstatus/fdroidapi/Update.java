package de.storchp.fdroidbuildstatus.fdroidapi;

import java.util.HashSet;
import java.util.Set;

public class Update {

    private final Set<String> disabled = new HashSet<>();

    private final Set<String> needsUpdate = new HashSet<>();

    public Set<String> getNeedsUpdate() {
        return needsUpdate;
    }

    public Set<String> getDisabled() {
        return disabled;
    }
}
