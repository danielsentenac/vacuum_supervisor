package com.gluonapplication;

import com.gluonhq.charm.glisten.control.Dialog;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

/**
 * Choice dialog of the Sensor O2 popup action buttons.
 *
 * The command goes to the SenO2 server (olserver38) as
 *   SenO2 SETREGISTER -t <device> -t <channel> -d <value>
 * e.g. device CB_O2, channel _ZONE_A_H60_ST.
 *
 * Sensors (*_ST of a detector): SenO2 selects the detector on the Sensitron
 * panel; 1 = acknowledge, 2 = acknowledge + reset, 3 = unset, 4 = set back to
 * normal (0 = check only, not offered here).
 * Relays (_SIREN_ST, _ELECTROVALVE_ST, _COMMAND_ELEC_ST): 1 = acknowledge,
 * 2 = acknowledge + reset.
 * The result is in the SenO2 log; the popup shows it at the next poll.
 */
public class DialogO2SensorAction extends Dialog {

    public static final String SERVER = "SenO2";

    private final String device;
    private final String channel;

    private DialogO2SensorAction(String title, String text, String _device, String _channel, String[][] choices) {
       device = _device;
       channel = _channel;
       setTitleText(title);
       setAutoHide(true);
       Label info = new Label(text);
       info.setWrapText(true);
       setContent(new VBox(info));
       for (String[] c : choices) addChoice(c[0], c[1]);
       Button cancelButton = new Button("CANCEL");
       cancelButton.setCancelButton(true);
       cancelButton.setOnAction(e -> hide());
       getButtons().add(cancelButton);
    }

    /** Dialog for a detector status channel, e.g. CB_O2 / _ZONE_A_H60_ST. */
    public static DialogO2SensorAction forSensor(String device, String channel) {
       return new DialogO2SensorAction(device + " " + channel.substring(1, channel.length() - 3),
             "Reset: acknowledge and reset the alarm/fault\n"
           + "Unset: disable the sensor (its alarms are ignored)\n"
           + "Set: put an unset sensor back in service",
             device, channel, new String[][] { {"RESET", "2"}, {"UNSET", "3"}, {"SET", "4"} });
    }

    /** Dialog for a panel relay (siren or electrovalve), e.g. NE_O2 / _COMMAND_ELEC_ST. */
    public static DialogO2SensorAction forRelay(String device, String channel, String what) {
       return new DialogO2SensorAction(device + " " + what,
             "Acknowledge: acknowledge the " + what.toLowerCase() + "\n"
           + "Reset: acknowledge and reset it",
             device, channel, new String[][] { {"ACKNOWLEDGE", "1"}, {"RESET", "2"} });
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
