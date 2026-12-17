package com.gluonapplication;

import java.util.function.Supplier;
import javafx.scene.control.Label;


public class SidePopupViewSensorO2 extends SidePopupViewData {

    public SidePopupViewSensorO2(String _fxml, String _name) {
       super(_fxml, _name);
       data = new DataSetSensorO2(name);
       bindActionButtons();
    }

    /** Wire the action labels of the popup to the SenO2 command dialog. */
    private void bindActionButtons() {
       // "<sensor>Action" next to each detector status circle
       for (DataElement el : data.list) {
          if (el.type != Type.CIRCLE_O2SENSOR_STATUS_COLOR) continue;
          String base = el.name.substring(0, el.name.length() - "Status".length());
          String[] dc = DialogO2SensorAction.splitChannel(el.svrName);
          if (dc != null)
             bind(base + "Action", () -> DialogO2SensorAction.forSensor(dc[0], dc[1]));
       }
       // Siren and electrovalve relays of each panel (the electrovalve channel name differs in CB)
       for (String b : new String[] {"CB", "NE", "WE"}) {
          String device = b + "_O2";
          String valve = b.equals("CB") ? "_ELECTROVALVE_ST" : "_COMMAND_ELEC_ST";
          bind("Alarm" + b + "Action", () -> DialogO2SensorAction.forRelay(device, "_SIREN_ST", "Alarm"));
          bind("Valve" + b + "Action", () -> DialogO2SensorAction.forRelay(device, valve, "Electrovalve"));
       }
    }

    private void bind(String id, Supplier<DialogO2SensorAction> dialog) {
       Label button = (Label) pane.lookup("#" + id);
       if (button == null) return;
       final String[] style = { "" };
       button.setOnMousePressed(e -> { style[0] = button.getStyle(); button.setStyle(ControlTypes.DECORATION_STYLE_PUSHED); });
       button.setOnMouseReleased(e -> button.setStyle(style[0]));
       button.setOnMouseClicked(e -> dialog.get().showAndWait());
    }
}
