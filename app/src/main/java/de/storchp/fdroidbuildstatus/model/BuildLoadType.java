package de.storchp.fdroidbuildstatus.model;

import java.util.Set;

public enum BuildLoadType {

    NONE() {
        @Override
        public BuildLoadType toggleRunning() {
            return RUNNING;
        }

        @Override
        public BuildLoadType toggleFinished() {
            return FINISHED;
        }
    },
    FINISHED(BuildRunType.FINISHED) {
        @Override
        public BuildLoadType toggleRunning() {
            return MERGED;
        }

        @Override
        public BuildLoadType toggleFinished() {
            return NONE;
        }
    },
    RUNNING(BuildRunType.RUNNING) {
        @Override
        public BuildLoadType toggleRunning() {
            return NONE;
        }

        @Override
        public BuildLoadType toggleFinished() {
            return MERGED;
        }
    },
    MERGED(BuildRunType.FINISHED, BuildRunType.RUNNING) {
        @Override
        public BuildLoadType toggleRunning() {
            return FINISHED;
        }

        @Override
        public BuildLoadType toggleFinished() {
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

    public abstract BuildLoadType toggleRunning();

    public abstract BuildLoadType toggleFinished();

}
