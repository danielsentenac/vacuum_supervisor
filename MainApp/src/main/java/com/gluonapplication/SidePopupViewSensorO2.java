package com.gluonapplication;

import javafx.scene.control.Label;


public class SidePopupViewSensorO2 extends SidePopupViewData {

    public SidePopupViewSensorO2(String _fxml, String _name) {
       super(_fxml, _name);
       data = new DataSetSensorO2(name);
       bindActionButtons();
    }

    /** Wire the "<sensor>Action" label next to each status circle to the SenO2 command dialog. */
    private void bindActionButtons() {
       for (DataElement el : data.list) {
          if (el.type != Type.CIRCLE_O2SENSOR_STATUS_COLOR) continue;
          String base = el.name.substring(0, el.name.length() - "Status".length());
          Label button = (Label) pane.lookup("#" + base + "Action");
          String[] dc = DialogO2SensorAction.splitChannel(el.svrName);
          if (button == null || dc == null) continue;
          final String[] style = { "" };
          button.setOnMousePressed(e -> { style[0] = button.getStyle(); button.setStyle(ControlTypes.DECORATION_STYLE_PUSHED); });
          button.setOnMouseReleased(e -> button.setStyle(style[0]));
          button.setOnMouseClicked(e ->
             new DialogO2SensorAction(dc[0] + " " + dc[1].substring(1, dc[1].length() - 3), dc[0], dc[1]).showAndWait());
       }
    }
}
