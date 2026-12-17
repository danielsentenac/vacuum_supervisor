package com.gluonapplication;

import com.gluonhq.charm.glisten.application.MobileApplication;
import com.gluonhq.charm.glisten.visual.MaterialDesignIcon;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import javafx.beans.InvalidationListener;
import javafx.beans.property.BooleanProperty;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * The notification list, opened from the bell icon of the header (or from the
 * system notification): all the alerts with their state, a switch to turn the
 * notifications on or off, and one switch per category.
 * Each alert has two buttons: remove, and show (the related view and, for an
 * instrument failure, the detail layer of the instrument).
 */
public class NotificationListDialog extends CompactDialog {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final DateTimeFormatter DAY_TIME = DateTimeFormatter.ofPattern("dd/MM HH:mm");
    private static NotificationListDialog current;

    private final NotificationCenter center = NotificationCenter.get();
    private final VBox list = new VBox(4);
    private final InvalidationListener refresh = o -> rebuild();

    /** Opens the list (once: a second call while it is shown does nothing). */
    public static void open() {
        if (current != null && current.isShowing()) return;
        current = new NotificationListDialog();
        current.showAndWait();
    }

    private NotificationListDialog() {
        rootNode.setMaxWidth(340);
        rootNode.setPrefWidth(340);
        setTitleText("Notifications");
        setAutoHide(true);

        CheckBox on = new CheckBox("Notifications on");
        on.selectedProperty().bindBidirectional(center.enabledProperty());
        Button catButton = new Button("Categories");
        catButton.getStyleClass().add("notif-small-button");
        HBox top = new HBox(8, on, catButton);
        top.setAlignment(Pos.CENTER_LEFT);

        FlowPane categories = new FlowPane(8, 2);
        for (Map.Entry<String, BooleanProperty> c : center.getCategoryEnabled().entrySet()) {
            CheckBox cb = new CheckBox(c.getKey().replace(" Alert", ""));
            cb.selectedProperty().bindBidirectional(c.getValue());
            cb.disableProperty().bind(center.enabledProperty().not());
            cb.setMinWidth(130);
            categories.getChildren().add(cb);
        }
        categories.setVisible(false);
        categories.setManaged(false);
        catButton.setOnAction(e -> {
            categories.setVisible(!categories.isVisible());
            categories.setManaged(categories.isVisible());
        });

        ScrollPane scroll = new ScrollPane(list);
        scroll.setFitToWidth(true);
        scroll.setPrefViewportHeight(260);
        scroll.setMaxHeight(300);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.getStyleClass().add("notif-list");

        VBox content = new VBox(6, top, categories, scroll);
        content.getStyleClass().add("notif-content");
        setContent(content);

        Button clearCleared = new Button("CLEAR CLEARED");
        clearCleared.setOnAction(e -> center.clearCleared());
        Button clearAll = new Button("CLEAR ALL");
        clearAll.setOnAction(e -> center.clearAll());
        Button close = new Button("CLOSE");
        close.setCancelButton(true);
        close.setOnAction(e -> hide());
        for (Button b : new Button[] { clearCleared, clearAll, close }) b.setMinWidth(0);
        getButtons().addAll(clearCleared, clearAll, close);

        center.getEntries().addListener(refresh);
        center.activeCountProperty().addListener(refresh);
        setOnHidden(e -> {
            center.getEntries().removeListener(refresh);
            center.activeCountProperty().removeListener(refresh);
        });
        rebuild();
    }

    private void rebuild() {
        list.getChildren().clear();
        if (!center.enabledProperty().get()) {
            list.getChildren().add(note("Notifications are off"));
            return;
        }
        if (center.getEntries().isEmpty()) {
            list.getChildren().add(note("No alert"));
            return;
        }
        for (NotificationCenter.Entry e : center.getEntries()) list.getChildren().add(row(e));
    }

    private static Label note(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("notif-note");
        return l;
    }

    private HBox row(NotificationCenter.Entry e) {
        boolean active = e.active.get();
        Label when = new Label(format(e.firstTime)
                + (active ? "  " : "  cleared " + format(e.lastTime) + "  ")
                + e.category.replace(" Alert", ""));
        when.getStyleClass().add("notif-when");
        Label msg = new Label(e.message);
        msg.setWrapText(true);
        msg.getStyleClass().add(active ? "notif-active" : "notif-cleared");
        VBox text = new VBox(0, when, msg);
        HBox.setHgrow(text, Priority.ALWAYS);
        // square icon buttons: remove, then show (only these react, not the whole row)
        Button remove = iconButton(MaterialDesignIcon.CLOSE, "Remove");
        remove.setOnAction(x -> center.dismiss(e));
        Button show = iconButton(MaterialDesignIcon.VISIBILITY, "Show the view (and the instrument)");
        if (e.viewId != null) {
            show.setOnAction(x -> {
                hide();
                Main main = (Main) MobileApplication.getInstance();
                if (main != null) main.openNotificationTarget(e.id, e.viewId);   // view + instrument layer
            });
        } else {
            show.setDisable(true);      // no related view
        }
        HBox row = new HBox(4, text, remove, show);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(3, 2, 3, 4));
        row.getStyleClass().add(active ? "notif-row-active" : "notif-row");
        return row;
    }

    private static Button iconButton(MaterialDesignIcon icon, String tip) {
        Button b = new Button(icon.text);
        b.getStyleClass().add("notif-icon");
        b.setTooltip(new javafx.scene.control.Tooltip(tip));
        return b;
    }

    private static String format(LocalDateTime t) {
        return t.toLocalDate().equals(LocalDate.now()) ? t.format(TIME) : t.format(DAY_TIME);
    }
}
