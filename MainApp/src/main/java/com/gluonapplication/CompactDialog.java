package com.gluonapplication;

import com.gluonhq.charm.glisten.control.Dialog;

/**
 * Dialog sized for phones: narrower than the Glisten default (which takes
 * almost the full screen width) and with a smaller base font. The relative
 * sizes of title, text and buttons come from vacsupervisor.css (em).
 */
public class CompactDialog extends Dialog {

    public static final double MAX_WIDTH = 300;   // logical px (dp on Android)
    public static final String BASE_FONT = "-fx-font-size: 12px;";

    public CompactDialog() {
       super();
       rootNode.setMaxWidth(MAX_WIDTH);
       rootNode.setPrefWidth(MAX_WIDTH);
       rootNode.setStyle(BASE_FONT);
    }
}
