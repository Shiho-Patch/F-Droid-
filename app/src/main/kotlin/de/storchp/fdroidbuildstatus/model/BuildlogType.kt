package de.storchp.fdroidbuildstatus.model;

public enum BuildlogType {
    ASK(null),
    LOG(".log"),
    GZ(".log.gz");

    private final String extension;

    BuildlogType(String extension) {
        this.extension = extension;
    }

    public String getExtension() {
        return extension;
    }

}
