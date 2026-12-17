package com.gluonapplication;

import com.gluonhq.charm.glisten.application.MobileApplication;
import com.gluonhq.charm.glisten.control.AppBar;
import com.gluonhq.charm.glisten.mvc.View;
import com.gluonhq.charm.glisten.visual.MaterialDesignIcon;
import com.gluonhq.charm.glisten.layout.layer.SidePopupView;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.geometry.Pos;

public class ViewGlobal extends ViewData {

    private static final double TITLE_ROOM = 160; // app bar width kept for the title "Global View - vX.Y.Z" (px)

    private String name;
    private String attribute;
    public ViewGlobal(String _fxml, String _name) {
        super(_fxml, _name);
        fxml = _fxml;
        name = _name; 
        data = new DataSetGlobal(name);
    }
  
    @Override
    protected void updateAppBar(AppBar appBar) {
        appBar.setStyle("-fx-font-size: 13");
        String version = AppVersion.get();
        appBar.setTitleText(version.isEmpty() ? "Global View" : "Global View - v" + version);
        // The icons do not all fit on a phone: they go in a strip that scrolls
        // sideways (drag it), leaving room for the title
        HBox icons = new HBox();
        icons.setAlignment(Pos.CENTER_RIGHT);
        icons.getChildren().add(MaterialDesignIcon.VPN_KEY.button(e -> {
           DialogPortalLogin.open(); // firewall portal login, to reach the server from outside Virgo
        }));
        icons.getChildren().add(MaterialDesignIcon.CONTROL_POINT.button(e -> {
           CreateAndShowSupervisorActionsSidePopupView("SUPERVISORACTIONS", "SUPERVISOR ACTIONS");
           setMouseTransparent(false);
        }));
        icons.getChildren().add(MaterialDesignIcon.INFO.button(e -> {
           CreateAndShowSensorO2SidePopupView("SENSORO2", "SENSOR O2");
           setMouseTransparent(false);
        }));
        icons.getChildren().add(MaterialDesignIcon.GRAIN.button(e -> {
           CreateAndShowParticleCounterSidePopupView("PCOUNTER", "Particle Counters");
           setMouseTransparent(false);
        }));
        icons.getChildren().add(MaterialDesignIcon.FLAG.button(e -> {
           CreateAndShowGlobalSidePopupView("GLOBALFLAGS", "Global Flags");
           setMouseTransparent(false);
        }));
        icons.getChildren().add(MaterialDesignIcon.BOOKMARK.button(e -> {
           CreateAndShowGlobalPlusSidePopupView("GLOBALFLAGSPLUS", "Global Flags Plus");
           setMouseTransparent(false);
        }));
        ScrollPane strip = new ScrollPane(icons);
        strip.getStyleClass().add("app-bar-icon-strip");
        strip.setPannable(true);
        strip.setFitToHeight(true);
        strip.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        strip.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        strip.setStyle("-fx-background-color: transparent; -fx-background: transparent; -fx-padding: 0;");
        strip.prefViewportWidthProperty().bind(icons.widthProperty());
        strip.maxWidthProperty().bind(appBar.widthProperty().subtract(TITLE_ROOM));
        strip.setHvalue(1.0);
        appBar.getActionItems().add(strip);
    }
    
    void CreateAndShowSensorO2SidePopupView(String fxml, String name) {
       if ( !MobileApplication.getInstance().isLayerPresent(name) ) {
          SidePopupViewData content = new SidePopupViewSensorO2(fxml, name);
          Label viewName = (Label) content.pane.lookup("#ViewName");
          viewName.setText(name + " Flags");
          try { 
             new Thread(content).start(); 
          }
          catch (Exception e) {
             e.printStackTrace();
          }
          ScrollPane scrollpane = createSidePopupScrollPane(content.pane);
          SidePopupView sidePopupView = new SidePopupView(scrollpane);
          bindSidePopupLifecycle(sidePopupView, content);
          MobileApplication.getInstance().addLayerFactory(name, () -> { return sidePopupView;});
       }
       MobileApplication.getInstance().showLayer(name);
   }

    void CreateAndShowParticleCounterSidePopupView(String fxml, String name) {
       if ( !MobileApplication.getInstance().isLayerPresent(name) ) {
          SidePopupViewData content = new SidePopupViewParticleCounter(fxml, name);
          Label viewName = (Label) content.pane.lookup("#ViewName");
          viewName.setText(name);
          try {
             new Thread(content).start();
          }
          catch (Exception e) {
             e.printStackTrace();
          }
          ScrollPane scrollpane = createSidePopupScrollPane(content.pane);
          SidePopupView sidePopupView = new SidePopupView(scrollpane);
          bindSidePopupLifecycle(sidePopupView, content);
          MobileApplication.getInstance().addLayerFactory(name, () -> { return sidePopupView;});
       }
       MobileApplication.getInstance().showLayer(name);
   }

    void CreateAndShowSupervisorActionsSidePopupView(String fxml, String name) {
       if ( !MobileApplication.getInstance().isLayerPresent(name) ) {
          SidePopupViewData content = new SidePopupViewSupervisorActions(fxml, name);
          Label viewName = (Label) content.pane.lookup("#ViewName");
          viewName.setText(name);
          try { 
             new Thread(content).start(); 
          }
          catch (Exception e) {
             e.printStackTrace();
          }
          ScrollPane scrollpane = createSidePopupScrollPane(content.pane);
          SidePopupView sidePopupView = new SidePopupView(scrollpane);
          bindSidePopupLifecycle(sidePopupView, content);
          MobileApplication.getInstance().addLayerFactory(name, () -> { return sidePopupView;});
       }
       MobileApplication.getInstance().showLayer(name);
   }

   void CreateAndShowGlobalSidePopupView(String fxml, String name) {
       if ( !MobileApplication.getInstance().isLayerPresent(name) ) {
          SidePopupViewData content = new SidePopupViewGlobal(fxml, name);
          Label viewName = (Label) content.pane.lookup("#ViewName");
          viewName.setText(name);
          try { 
             new Thread(content).start(); 
          }
          catch (Exception e) {
             e.printStackTrace();
          }
          ScrollPane scrollpane = createSidePopupScrollPane(content.pane);
          SidePopupView sidePopupView = new SidePopupView(scrollpane);
          bindSidePopupLifecycle(sidePopupView, content);
          MobileApplication.getInstance().addLayerFactory(name, () -> { return sidePopupView;});
       }
       MobileApplication.getInstance().showLayer(name);
   }
   
   void CreateAndShowGlobalPlusSidePopupView(String fxml, String name) {
       if ( !MobileApplication.getInstance().isLayerPresent(name) ) {
          SidePopupViewData content = new SidePopupViewGlobalPlus(fxml, name);
          Label viewName = (Label) content.pane.lookup("#ViewName");
          viewName.setText(name);
          try { 
             new Thread(content).start(); 
          }
          catch (Exception e) {
             e.printStackTrace();
          }
          ScrollPane scrollpane = createSidePopupScrollPane(content.pane);
          SidePopupView sidePopupView = new SidePopupView(scrollpane);
          bindSidePopupLifecycle(sidePopupView, content);
          MobileApplication.getInstance().addLayerFactory(name, () -> { return sidePopupView;});
       }
       MobileApplication.getInstance().showLayer(name);
   }
}
