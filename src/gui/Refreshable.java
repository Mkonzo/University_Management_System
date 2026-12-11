package gui;

/** A panel that can reload its data (the dashboard calls this when the tab is opened). */
public interface Refreshable {
    void refresh();
}

