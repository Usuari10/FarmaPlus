module com.farmaplus {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;
    requires org.kordamp.ikonli.core;           // ✅ AGREGAR
    requires org.kordamp.ikonli.javafx;
    requires org.kordamp.ikonli.materialdesign2;
    requires org.slf4j;
    requires org.apache.poi.poi;
    requires org.apache.poi.ooxml;

    uses org.kordamp.ikonli.IkonHandler;
    uses org.kordamp.ikonli.IkonProvider;

    opens controller to javafx.fxml;
    opens model to javafx.base;
    opens app to javafx.graphics;
}