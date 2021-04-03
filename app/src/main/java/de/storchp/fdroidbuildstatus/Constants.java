package de.storchp.fdroidbuildstatus;

public interface Constants {

    interface APPS {
        String ID = "id";
        String NAME = "name";
        String FAVOURITE = "favourite";
    }

    interface BUILDS {
        String BUILD_RUN_TYPE = "buildRunType";
        String ID = "id";
        String VERSION = "version";
        String VERSION_CODE = "versionCode";
        String STATUS = "status";
        String LOG = "error"; // was previous only error log
        String METADATA_PATH = "metadatapath";
        String SOURCE_CODE = "sourceCode";
    }

    interface BUILD_RUNS {
        String BUILD_RUN_TYPE = "buildRunType";
        String START = "start";
        String END = "end";
        String LAST_MODIFIED = "lastModified";
        String LAST_UPDATED = "lastUpdated";
        String MAX_BUILD_TIME_REACHED = "maxBuildTimeReached";
        String SUBCOMMAND = "subcommand";
        String DATA_COMMIT_ID = "commitId";
    }

    interface DISABLED {
        String ID = "id";
    }

    interface NEEDS_UPDATE {
        String ID = "id";
    }

}
