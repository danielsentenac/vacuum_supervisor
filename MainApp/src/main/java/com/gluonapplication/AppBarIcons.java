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
 * Header (app bar) of every view, compact and on two rows:
 *
 *   [<-]  title ..................... [bell]
 *   [^ ]  ........ icons of the view, right-aligned under the bell
 *         (scroll sideways when they do not all fit)
 *
 * The left column holds the back arrow (navigation icon) and, below it, the
 * "^" icon (back to the Global view). Icons are sized like the title text
 * (vacsupervisor.css, .app-bar-header). Views keep calling
 * appBar.setNavIcon(...), setTitleText(...) and getActionItems().add(...):
 * everything is moved into this layout right after.
 */
public final class AppBarIcons {

    private static AppBar bar;
    private static final Label title = new Label();
    private static final HBox icons = new HBox();
    private static final VBox navColumn = new VBox();
    private static ScrollPane strip;
    private static HBox row1;
    private static HBox header;
    private static boolean pending;

    private AppBarIcons() {}

    public static void install(AppBar appBar) {
        bar = appBar;
        title.getStyleClass().add("app-bar-title");
        title.setMinWidth(0);
        title.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(title, Priority.ALWAYS);

        icons.getStyleClass().add("app-bar-icons");
        icons.setAlignment(Pos.CENTER_RIGHT);   // right-aligned, under the bell
        strip = new ScrollPane(icons);
        strip.getStyleClass().add("app-bar-icon-strip");
        strip.setPannable(true);
        strip.setFitToHeight(true);
        strip.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        strip.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        strip.setStyle("-fx-background-color: transparent; -fx-background: transparent; -fx-padding: 0;");
        strip.setMaxWidth(Double.MAX_VALUE);
        // icons at least as wide as the strip, so that they stay on the right when they fit
        strip.viewportBoundsProperty().addListener((o, a, v) -> icons.setMinWidth(v.getWidth()));

        row1 = new HBox(title, createBell());
        row1.setAlignment(Pos.CENTER_LEFT);
        row1.getStyleClass().add("app-bar-row1");
        VBox rows = new VBox(row1, strip);
        rows.setFillWidth(true);
        HBox.setHgrow(rows, Priority.ALWAYS);

        navColumn.getStyleClass().add("app-bar-nav-column");
        navColumn.setAlignment(Pos.TOP_CENTER);
        header = new HBox(navColumn, rows);
        header.getStyleClass().add("app-bar-header");
        header.setMaxWidth(Double.MAX_VALUE);

        InvalidationListener later = o -> schedule();
        appBar.getActionItems().addListener(later);
        appBar.titleTextProperty().addListener(later);
        appBar.titleProperty().addListener(later);
        appBar.navIconProperty().addListener(later);
        schedule();
    }

    private static void schedule() {
        if (pending) return;
        pending = true;
        Platform.runLater(() -> { pending = false; rebuild(); });
    }

    private static boolean isUpArrow(Node n) {
        return n instanceof Button
            && MaterialDesignIcon.KEYBOARD_ARROW_UP.text.equals(((Button) n).getText());
    }

    private static void rebuild() {
        ObservableList<Node> items = bar.getActionItems();
        String text = bar.getTitleText();
        // the title text is emptied once moved to row 1: a non-empty one means a view was (re)entered
        boolean newView = text != null && !text.isEmpty();
        if (newView) {
            title.setText(text);
            bar.setTitleText("");
            icons.getChildren().clear();
            navColumn.getChildren().clear();
        }
        Node nav = bar.getNavIcon();
        if (nav != null) {
            bar.setNavIcon(null);           // shown in our left column
            if (nav instanceof Button && MaterialDesignIcon.ARROW_BACK.text.equals(((Button) nav).getText()))
                ((Button) nav).setText(MaterialDesignIcon.KEYBOARD_ARROW_LEFT.text);   // "<", like the "^" below
            navColumn.getChildren().add(0, nav);
        }
        if (!items.isEmpty()) {
            Node[] added = items.toArray(new Node[0]);
            items.clear();
            for (Node n : added) {
                if (isUpArrow(n)) navColumn.getChildren().add(n);   // below the back arrow
                else icons.getChildren().add(n);
            }
        }
        boolean hasIcons = !icons.getChildren().isEmpty();
        strip.setVisible(hasIcons);
        strip.setManaged(hasIcons);
        strip.setHvalue(1.0);                    // when they do not all fit: show the right end
        boolean hasNav = !navColumn.getChildren().isEmpty();
        navColumn.setVisible(hasNav);
        navColumn.setManaged(hasNav);
        if (bar.getTitle() != header) bar.setTitle(header);

        // Glisten gives the title box its preferred width and the rest to its own (now
        // empty) icon area: ask for the whole bar
        if (!header.prefWidthProperty().isBound()) {
            Node navArea = bar.lookup(".nav-area");
            if (navArea instanceof Region) {
                Region n = (Region) navArea;
                header.prefWidthProperty().bind(Bindings.createDoubleBinding(
                        () -> Math.max(0, bar.getWidth() - n.getWidth() - 4 - bar.getPadding().getLeft() - bar.getPadding().getRight()),
                        bar.widthProperty(), n.widthProperty()));
            }
        }
        Platform.runLater(AppBarIcons::fitHeight);
    }

    /**
     * Header height from its rows: the icon size depends on the screen density
     * (much larger on a phone than on the desktop), so no fixed height.
     */
    private static void fitHeight() {
        header.applyCss();
        // the scroll strip is as high as its icons (Glisten's scroll pane is taller by default)
        double ih = icons.prefHeight(-1);
        strip.setMinHeight(ih);
        strip.setPrefViewportHeight(ih);
        strip.setPrefHeight(ih);
        strip.setMaxHeight(ih);
        double h = header.prefHeight(-1) + bar.getPadding().getTop() + bar.getPadding().getBottom() + 2;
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
            MaterialDesignIcon icon = on ? (n > 0 ? MaterialDesignIcon.NOTIFICATIONS_ACTIVE : MaterialDesignIcon.NOTIFICATIONS)
                                         : MaterialDesignIcon.NOTIFICATIONS_OFF;
            button.setText(icon.text);
            badge.setText(n > 99 ? "99+" : Integer.toString(n));
            badge.setVisible(on && n > 0);
        };
        center.activeCountProperty().addListener(o -> update.run());
        center.enabledProperty().addListener(o -> update.run());
        update.run();
        return p;
    }
}
