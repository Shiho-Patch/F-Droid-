package de.storchp.fdroidbuildstatus.model;

public class NotFoundBuildItem extends BuildItem {
    public NotFoundBuildItem(final String searchString, final String name) {
        super();
        setId(searchString);
        setName(name);
    }

}
