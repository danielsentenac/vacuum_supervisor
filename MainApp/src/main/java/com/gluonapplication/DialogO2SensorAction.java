package com.gluonapplication;

import com.gluonhq.charm.glisten.control.Dialog;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

/**
 * Choice dialog of the Sensor O2 popup "Action" buttons.
 *
 * The command goes to the SenO2 server (olserver38) as
 *   SenO2 SETREGISTER -t <device> -t <channel> -d <value>
 * e.g. device CB_O2, channel _ZONE_A_H60_ST. SenO2 selects the detector on
 * the Sensitron panel and applies the value:
 *   1 = acknowledge, 2 = acknowledge + reset, 3 = unset, 4 = set back to normal
 * (0 = check only, not offered here). The result is in the SenO2 log; the
 * status circle shows it at the next poll.
 */
public class DialogO2SensorAction extends Dialog {

    public static final String SERVER = "SenO2";

    private final String device;
    private final String channel;

    public DialogO2SensorAction(String title, String _device, String _channel) {
       device = _device;
       channel = _channel;
       setTitleText(title);
       setAutoHide(true);
       Label info = new Label("Reset: acknowledge and reset the alarm/fault\n"
                            + "Unset: disable the sensor (its alarms are ignored)\n"
                            + "Set: put an unset sensor back in service");
       info.setWrapText(true);
       setContent(new VBox(info));
       addChoice("RESET", "2");
       addChoice("UNSET", "3");
       addChoice("SET", "4");
       Button cancelButton = new Button("CANCEL");
       cancelButton.setCancelButton(true);
       cancelButton.setOnAction(e -> hide());
       getButtons().add(cancelButton);
    }

    private void addChoice(String text, String value) {
       Button b = new Button(text);
       b.setOnAction(e -> {
          hide();
          ControlCommand.getInstance().setCommand(SERVER, "SETREGISTER", device, channel,
                                                  value, 500, true, "Authorize", true);
       });
       getButtons().add(b);
    }

    /** VAC_CB_O2_ZONE_A_H60_ST -> { "CB_O2", "_ZONE_A_H60_ST" }, null if not an O2 status channel. */
    public static String[] splitChannel(String svrName) {
       String s = svrName.startsWith("VAC_") ? svrName.substring(4) : svrName;
       int i = s.indexOf("_O2_");
       if (i < 0 || !s.endsWith("_ST")) return null;
       return new String[] { s.substring(0, i + 3), s.substring(i + 3) };
    }
}
