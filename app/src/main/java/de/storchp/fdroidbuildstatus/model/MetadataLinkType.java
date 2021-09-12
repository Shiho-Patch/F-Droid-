package de.storchp.fdroidbuildstatus.model;

public enum MetadataLinkType {
    ASK(null),
    YAML("raw/"),
    GITLAB("blob/");

    private final String path;

    MetadataLinkType(final String path) {
        this.path = path;
    }

    public static final String GITLAB_FDROIDDATA_BASE_URI = "https://gitlab.com/fdroid/fdroiddata/-/";

    public String getMetadataBaseUri() {
        return path != null ? GITLAB_FDROIDDATA_BASE_URI + path : null;
    }

}
