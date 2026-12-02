package dev.grapeofwrath.ardanborn.heritage;

/// A power's id, title and description. The docs generator reads them from the `super(...)` call.
public abstract class BasePower implements Power {
    private final String id;
    private final String title;
    private final String description;

    protected BasePower(String id, String title, String description) {
        this.id = id;
        this.title = title;
        this.description = description;
    }

    @Override
    public final String id() {
        return id;
    }

    @Override
    public final String title() {
        return title;
    }

    @Override
    public final String description() {
        return description;
    }
}
