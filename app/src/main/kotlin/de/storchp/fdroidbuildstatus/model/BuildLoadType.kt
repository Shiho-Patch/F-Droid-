package de.storchp.fdroidbuildstatus.model;

import java.util.Set;

public enum BuildLoadType {

    RUNNING(BuildRunType.RUNNING) {
        @Override
        public BuildLoadType toggle() {
            return FINISHED;
        }
    },
    FINISHED(BuildRunType.FINISHED) {
        @Override
        public BuildLoadType toggle() {
            return MERGED;
        }
    },
    MERGED(BuildRunType.FINISHED, BuildRunType.RUNNING) {
        @Override
        public BuildLoadType toggle() {
            return RUNNING;
        }
    };

    private final Set<BuildRunType> buildRunTypes;

    BuildLoadType(BuildRunType... buildRunTypes) {
        this.buildRunTypes = Set.of(buildRunTypes);
    }

    public Set<BuildRunType> getBuildRunTypes() {
        return buildRunTypes;
    }

    public abstract BuildLoadType toggle();

}
