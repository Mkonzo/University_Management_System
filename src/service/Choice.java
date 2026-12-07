package service;

/** An item for a drop-down box: an id to use in SQL plus the text to show the user. */
public class Choice {
    public final String id;
    public final String label;

    public Choice(String id, String label) {
        this.id = id;
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
