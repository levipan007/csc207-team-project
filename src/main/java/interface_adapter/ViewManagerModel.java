package interface_adapter;

import java.util.ArrayList;
import java.util.List;

/**
 * Remembers which screen is showing (login, sign up, or the logged-in app).
 * Same as the ViewManagerModel in the course ca-login example.
 */
public class ViewManagerModel {
    private final List<ViewManagerModelListener> listeners = new ArrayList<>();
    private String currentViewName = "";

    public String getCurrentViewName() {
        return currentViewName;
    }

    public void setState(String viewName) {
        currentViewName = viewName;
    }

    public void addListener(ViewManagerModelListener listener) {
        listeners.add(listener);
    }

    public void notifyViewChanged() {
        for (ViewManagerModelListener listener : new ArrayList<>(listeners)) {
            listener.viewChanged();
        }
    }
}
