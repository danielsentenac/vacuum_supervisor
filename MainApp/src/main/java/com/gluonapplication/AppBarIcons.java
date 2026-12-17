package com.gluonapplication;

import com.gluonhq.charm.glisten.control.AppBar;
import com.gluonhq.charm.glisten.visual.MaterialDesignIcon;
import javafx.application.Platform;
import javafx.beans.InvalidationListener;
import javafx.beans.binding.Bindings;
import javafx.collections.ObservableList;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/**
 * Header (app bar) on two rows, for every view:
 *   row 1: the title and the notification bell (NotificationListDialog),
 *   row 2: the icons of the view, in a strip that scrolls sideways (drag it)
 *          when they do not all fit, so that they keep their normal size.
 * Views keep calling appBar.setTitleText(...) and appBar.getActionItems().add(...):
 * the title and the icons are moved into the two rows right after.
 */
public final class AppBarIcons {

    private static AppBar bar;
    private static final Label title = new Label();
    private static final HBox icons = new HBox();
    private static ScrollPane strip;
    private static VBox header;
    private static StackPane bell;
    private static HBox row1;
    private static boolean pending;

    private AppBarIcons() {}

    public static void install(AppBar appBar) {
        bar = appBar;
        title.getStyleClass().add("app-bar-title");
        title.setMinWidth(0);
        HBox.setHgrow(title, Priority.ALWAYS);
        title.setMaxWidth(Double.MAX_VALUE);

        icons.setAlignment(Pos.CENTER_LEFT);
        strip = new ScrollPane(icons);
        strip.getStyleClass().add("app-bar-icon-strip");
        strip.setPannable(true);
        strip.setFitToHeight(true);
        strip.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        strip.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        strip.setStyle("-fx-background-color: transparent; -fx-background: transparent; -fx-padding: 0;");
        strip.setMaxWidth(Double.MAX_VALUE);

        bell = createBell();
        row1 = new HBox(title, bell);
        row1.setAlignment(Pos.CENTER_LEFT);
        row1.getStyleClass().add("app-bar-row1");
        header = new VBox(row1, strip);
        header.getStyleClass().add("app-bar-header");
        header.setMaxWidth(Double.MAX_VALUE);
        header.setFillWidth(true);

        InvalidationListener later = o -> schedule();
        appBar.getActionItems().addListener(later);
        appBar.titleTextProperty().addListener(later);
        appBar.titleProperty().addListener(later);
        schedule();
    }

    private static void schedule() {
        if (pending) return;
        pending = true;
        Platform.runLater(() -> { pending = false; rebuild(); });
    }

    private static void rebuild() {
        ObservableList<Node> items = bar.getActionItems();
        String text = bar.getTitleText();
        // the title text is emptied once moved to row 1: a non-empty one means a view was (re)entered
        boolean newView = text != null && !text.isEmpty();
        if (newView || !items.isEmpty()) {
            // a view sets its title then adds its icons: they replace the previous ones
            Node[] added = items.toArray(new Node[0]);
            items.clear();
            if (newView) icons.getChildren().clear();
            icons.getChildren().addAll(added);
        }
        if (newView) {
            title.setText(text);
            bar.setTitleText("");    // shown by our own label, in row 1
        }
        boolean hasIcons = !icons.getChildren().isEmpty();
        strip.setVisible(hasIcons);
        strip.setManaged(hasIcons);
        strip.setHvalue(0);
        if (bar.getTitle() != header) bar.setTitle(header);
        Platform.runLater(AppBarIcons::fitHeight);
        // Glisten gives the title box its preferred width and the rest to its own (now
        // empty) icon area: ask for the whole bar minus the navigation icon
        if (!header.prefWidthProperty().isBound()) {
            Node nav = bar.lookup(".nav-area");
            if (nav instanceof Region) {
                Region navArea = (Region) nav;
                header.prefWidthProperty().bind(Bindings.createDoubleBinding(
                        () -> Math.max(0, bar.getWidth() - navArea.getWidth() - 4 - bar.getPadding().getLeft() - bar.getPadding().getRight()),
                        bar.widthProperty(), navArea.widthProperty()));
            }
        }
    }

    /**
     * Header height from its two rows: the icon size depends on the screen
     * density (much larger on a phone than on the desktop), so no fixed height.
     */
    private static void fitHeight() {
        header.applyCss();
        double h = row1.prefHeight(-1) + (strip.isManaged() ? icons.prefHeight(-1) : 0)
                 + bar.getPadding().getTop() + bar.getPadding().getBottom() + 4;
        if (Math.abs(bar.getMinHeight() - h) > 0.5) {
            bar.setMinHeight(h);
            bar.setPrefHeight(h);
            bar.setMaxHeight(h);
        }
    }

    private static StackPane createBell() {
        NotificationCenter center = NotificationCenter.get();
        Button button = MaterialDesignIcon.NOTIFICATIONS.button(e -> NotificationListDialog.open());
        Label badge = new Label();
        badge.getStyleClass().add("notif-badge");
        badge.setMouseTransparent(true);
        StackPane.setAlignment(badge, Pos.TOP_RIGHT);
        StackPane p = new StackPane(button, badge);
        p.getStyleClass().add("app-bar-bell");
        Runnable update = () -> {
            int n = center.activeCountProperty().get();
            boolean on = center.enabledProperty().get();
            button.setGraphic((on ? (n > 0 ? MaterialDesignIcon.NOTIFICATIONS_ACTIVE : MaterialDesignIcon.NOTIFICATIONS)
                                  : MaterialDesignIcon.NOTIFICATIONS_OFF).graphic());
            badge.setText(n > 99 ? "99+" : Integer.toString(n));
            badge.setVisible(on && n > 0);
        };
        center.activeCountProperty().addListener(o -> update.run());
        center.enabledProperty().addListener(o -> update.run());
        update.run();
        return p;
    }
}
