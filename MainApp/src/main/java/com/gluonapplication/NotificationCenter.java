package com.gluonapplication;

import com.gluonhq.charm.down.Services;
import com.gluonhq.charm.down.plugins.LocalNotificationsService;
import com.gluonhq.charm.down.plugins.Notification;
import com.gluonhq.charm.down.plugins.StorageService;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.time.LocalDateTime;
import java.time.ZonedDateTime;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import javafx.application.Platform;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

/**
 * One list for all the alerts raised by the notification services (TurboBox,
 * Golden, Valve, UPS, ...), shown from the bell icon of the header.
 *
 * - An alert stays in the list while its condition lasts ("active"), then is
 *   kept as "cleared" until the user removes it.
 * - Notifications can be switched off globally or per category; the choice is
 *   stored in the app private storage.
 * - On the phone a single system notification summarises the active alerts
 *   (instead of one system notification per alert); tapping it opens the list.
 *
 * raise() and endCycle() are called from the polling threads; the list is only
 * changed on the JavaFX thread.
 */
public final class NotificationCenter {

    /** Id of the single system notification. */
    public static final String SUMMARY_ID = "VACSUP_ALERTS";

    public static final String[] CATEGORIES = {
        "TurboBox Alert", "TurboTemp Alert", "TurboBoxTemp Alert", "TurboPower Alert",
        "Golden Alert", "Rack Alert", "Valve Alert", "UPS Alert", "O2 Sensor Alert",
        "Ionic Alert", "Compress Air Alert"
    };

    private static final String FILE_NAME = "notifications.properties";
    private static final NotificationCenter INSTANCE = new NotificationCenter();

    public static NotificationCenter get() {
        return INSTANCE;
    }

    /** One alert of the list. */
    public static final class Entry {
        public final String id;
        public final String category;
        public final String viewId;
        public final LocalDateTime firstTime;
        public String message;
        public LocalDateTime lastTime;
        public final BooleanProperty active = new SimpleBooleanProperty(true);

        Entry(String id, String category, String message) {
            this.id = id;
            this.category = category;
            this.message = message;
            this.viewId = NotificationData.getRelatedViewId(id);
            this.firstTime = LocalDateTime.now();
            this.lastTime = firstTime;
        }
    }

    private final ObservableList<Entry> entries = FXCollections.observableArrayList();
    private final IntegerProperty activeCount = new SimpleIntegerProperty(0);
    private final BooleanProperty enabled = new SimpleBooleanProperty(true);
    private final Map<String, BooleanProperty> categoryEnabled = new LinkedHashMap<>();
    /** Alerts removed by the user while still active (id -> category): not shown again until they clear. */
    private final Map<String, String> dismissed = new LinkedHashMap<>();
    private int notifiedCount = -1;

    private NotificationCenter() {
        Properties p = load();
        enabled.set(!"false".equals(p.getProperty("enabled")));
        for (String c : CATEGORIES) {
            BooleanProperty b = new SimpleBooleanProperty(!"false".equals(p.getProperty("category." + c)));
            b.addListener((o, a, v) -> { save(); if (!v) removeCategory(c); });
            categoryEnabled.put(c, b);
        }
        enabled.addListener((o, a, v) -> { save(); if (!v) { entries.clear(); dismissed.clear(); update(); } });
    }

    public ObservableList<Entry> getEntries() { return entries; }
    public IntegerProperty activeCountProperty() { return activeCount; }
    public BooleanProperty enabledProperty() { return enabled; }
    public Map<String, BooleanProperty> getCategoryEnabled() { return categoryEnabled; }

    private boolean accepts(String category) {
        BooleanProperty b = categoryEnabled.get(category);
        return enabled.get() && (b == null || b.get());
    }

    /** Called by a polling thread for every alert condition found in this cycle. */
    public void raise(String category, String id, String message) {
        Platform.runLater(() -> {
            if (!accepts(category) || dismissed.containsKey(id)) return;
            for (Entry e : entries) {
                if (e.id.equals(id)) {
                    e.message = message;
                    e.lastTime = LocalDateTime.now();
                    if (!e.active.get()) {
                        // came back: move it to the top again
                        e.active.set(true);
                        entries.remove(e);
                        entries.add(0, e);
                        update();
                    }
                    return;
                }
            }
            System.out.println("NOTIFICATION " + category + ": " + message);
            entries.add(0, new Entry(id, category, message));
            update();
        });
    }

    /**
     * Called by a polling thread after a complete read: the alerts not raised
     * again are cleared, except those of channels that could not be read
     * (unknownNames: the alert id is the channel name, or "TYPE:" + name).
     */
    public void endCycle(String category, Set<String> raisedIds, Set<String> unknownNames) {
        Set<String> raised = new HashSet<>(raisedIds);
        Set<String> unknown = new HashSet<>(unknownNames);
        Platform.runLater(() -> {
            boolean changed = false;
            for (Entry e : entries) {
                if (e.category.equals(category) && e.active.get()
                        && !raised.contains(e.id) && !isUnknown(e.id, unknown)) {
                    e.active.set(false);
                    e.lastTime = LocalDateTime.now();
                    changed = true;
                }
            }
            dismissed.entrySet().removeIf(d -> d.getValue().equals(category)
                    && !raised.contains(d.getKey()) && !isUnknown(d.getKey(), unknown));
            if (changed) update();
        });
    }

    private static boolean isUnknown(String id, Set<String> unknownNames) {
        for (String n : unknownNames) if (id.equals(n) || id.endsWith(":" + n)) return true;
        return false;
    }

    /** Removes one alert; an active one stays hidden until its condition clears. */
    public void dismiss(Entry e) {
        if (e.active.get()) dismissed.put(e.id, e.category);
        entries.remove(e);
        update();
    }

    public void clearCleared() {
        entries.removeIf(e -> !e.active.get());
        update();
    }

    public void clearAll() {
        for (Entry e : entries) if (e.active.get()) dismissed.put(e.id, e.category);
        entries.clear();
        update();
    }

    private void removeCategory(String category) {
        entries.removeIf(e -> e.category.equals(category));
        update();
    }

    private void update() {
        int n = 0;
        for (Entry e : entries) if (e.active.get()) n++;
        activeCount.set(n);
        updateSystemNotification(n);
    }

    /** One system notification for all the active alerts, renewed only when there are new ones. */
    private void updateSystemNotification(int n) {
        if (n == notifiedCount || (n < notifiedCount && n > 0)) {
            if (n < notifiedCount) notifiedCount = n;
            return;
        }
        notifiedCount = n;
        try {
            Services.get(LocalNotificationsService.class).ifPresent(service -> {
                service.getNotifications().removeIf(x -> SUMMARY_ID.equals(x.getId()));
                if (n == 0) return;
                String last = entries.isEmpty() ? "" : entries.get(0).message;
                service.getNotifications().add(new Notification(SUMMARY_ID, "Vacuum Supervisor",
                        n + (n == 1 ? " active alert: " : " active alerts, last: ") + last,
                        ZonedDateTime.now().plusSeconds(2),
                        () -> Platform.runLater(NotificationListDialog::open)));
            });
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // --- Stored settings

    private static File file() {
        File dir = null;
        try {
            dir = Services.get(StorageService.class).flatMap(StorageService::getPrivateStorage).orElse(null);
        } catch (Throwable ignored) {
            // no storage service on this platform
        }
        if (dir == null) dir = new File(System.getProperty("user.home", "."), ".vacuum_supervisor");
        return new File(dir, FILE_NAME);
    }

    private static Properties load() {
        Properties p = new Properties();
        File f = file();
        if (f.isFile()) {
            try (InputStream in = new FileInputStream(f)) {
                p.load(in);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        return p;
    }

    private void save() {
        Properties p = new Properties();
        p.setProperty("enabled", Boolean.toString(enabled.get()));
        for (Map.Entry<String, BooleanProperty> c : categoryEnabled.entrySet())
            p.setProperty("category." + c.getKey(), Boolean.toString(c.getValue().get()));
        File f = file();
        try {
            f.getParentFile().mkdirs();
            try (OutputStream out = new FileOutputStream(f)) {
                p.store(out, "Vacuum Supervisor notifications");
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
