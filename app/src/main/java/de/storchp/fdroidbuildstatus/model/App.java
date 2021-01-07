package de.storchp.fdroidbuildstatus.model;

import java.util.Objects;

public class App {

    private String id;

    private boolean favourite;
    private String name;

    public String getId() {
        return id;
    }

    public void setId(final String id) {
        this.id = id;
    }

    public boolean isFavourite() {
        return favourite;
    }

    public void setFavourite(final boolean favourite) {
        this.favourite = favourite;
    }

    @Override
    public boolean equals(final Object o) {
        if (this == o) return true;
        if (!(o instanceof App)) return false;
        final App app = (App) o;
        return id.equals(app.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    public void setName(final String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

}
