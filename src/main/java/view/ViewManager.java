package view;

import interface_adapter.ViewManagerModel;
import interface_adapter.ViewManagerModelListener;
import java.awt.CardLayout;
import javax.swing.JPanel;

/** Shows the screen named in the ViewManagerModel. Same as in the course ca-login example. */
public class ViewManager implements ViewManagerModelListener {
    private final JPanel views;
    private final CardLayout cardLayout;
    private final ViewManagerModel viewManagerModel;

    public ViewManager(JPanel views, CardLayout cardLayout, ViewManagerModel viewManagerModel) {
        this.views = views;
        this.cardLayout = cardLayout;
        this.viewManagerModel = viewManagerModel;
        viewManagerModel.addListener(this);
    }

    @Override
    public void viewChanged() {
        cardLayout.show(views, viewManagerModel.getCurrentViewName());
        views.revalidate();
        views.repaint();
    }
}
