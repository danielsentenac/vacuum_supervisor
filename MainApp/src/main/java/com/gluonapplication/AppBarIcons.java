package com.gluonapplication;

import com.gluonhq.charm.glisten.control.AppBar;
import javafx.application.Platform;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;

/**
 * Puts the header (app bar) icons of every view in a strip that scrolls
 * sideways (drag it) when they do not all fit, so that the icons keep their
 * normal size and the title keeps some room. Views keep adding their icons
 * with appBar.getActionItems().add(...): the icons are moved into the strip
 * right after.
 */
public final class AppBarIcons {

    /** App bar width kept for the navigation icon and the title (px). */
    public static final double TITLE_ROOM = 150;
    private static final String STRIP = "app-bar-icon-strip";

    private AppBarIcons() {}

    public static void install(AppBar appBar) {
        ObservableList<Node> items = appBar.getActionItems();
        items.addListener((ListChangeListener<Node>) c -> {
            if (needsWrap(items)) Platform.runLater(() -> wrap(appBar));
        });
        wrap(appBar);
    }

    private static boolean needsWrap(ObservableList<Node> items) {
        for (Node n : items) if (!n.getStyleClass().contains(STRIP)) return true;
        return false;
    }

    private static void wrap(AppBar appBar) {
        ObservableList<Node> items = appBar.getActionItems();
        if (!needsWrap(items)) return;
        HBox icons = new HBox();
        icons.setAlignment(Pos.CENTER_RIGHT);
        for (Node n : items.toArray(new Node[0])) {
            if (n.getStyleClass().contains(STRIP)) icons.getChildren().addAll(((HBox) ((ScrollPane) n).getContent()).getChildren());
            else icons.getChildren().add(n);
        }
        ScrollPane strip = new ScrollPane(icons);
        strip.getStyleClass().add(STRIP);
        strip.setPannable(true);
        strip.setFitToHeight(true);
        strip.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        strip.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        strip.setStyle("-fx-background-color: transparent; -fx-background: transparent; -fx-padding: 0;");
        strip.prefViewportWidthProperty().bind(icons.widthProperty());
        strip.maxWidthProperty().bind(appBar.widthProperty().subtract(TITLE_ROOM));
        strip.setHvalue(1.0);
        items.setAll(strip);
    }
}
