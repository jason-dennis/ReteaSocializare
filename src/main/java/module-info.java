/**
 * The social network application with a JavaFX interface.
 */
module reteasocializare {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;
    requires org.postgresql.jdbc;

    opens ui to javafx.fxml;
    exports ui;
}