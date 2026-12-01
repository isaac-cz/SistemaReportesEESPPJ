module org.eesppj.sistemareportesapp {
    requires javafx.controls;
    requires javafx.fxml;
    requires atlantafx.base;
    requires org.kordamp.ikonli.javafx;
    requires org.kordamp.ikonli.feather;
    requires java.sql;

    opens org.eesppj.sistemareportesapp.controller to javafx.fxml;
    exports org.eesppj.sistemareportesapp.controller;

    opens org.eesppj.sistemareportesapp to javafx.fxml;
    exports org.eesppj.sistemareportesapp;

    requires java.desktop;
    requires jasperreports;

    requires org.apache.poi.poi;
    requires org.apache.poi.ooxml;

    opens org.eesppj.sistemareportesapp.model to javafx.base;
    exports org.eesppj.sistemareportesapp.model;
}