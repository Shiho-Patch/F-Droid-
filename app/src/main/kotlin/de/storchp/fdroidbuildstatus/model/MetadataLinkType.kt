package de.storchp.fdroidbuildstatus.model;

public enum MetadataLinkType {
    ASK(null),
    YAML("raw/"),
    GITLAB("blob/");

    public static final String GITLAB_FDROIDDATA_BASE_URI = "https://gitlab.com/fdroid/fdroiddata/-/";

    private final String path;

    MetadataLinkType(String path) {
        this.path = path;
    }

    public String getMetadataBaseUri() {
        return path != null ? GITLAB_FDROIDDATA_BASE_URI + path : null;
    }

}
