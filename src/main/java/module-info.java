module org.example.premierleague {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.xml;
    requires java.sql;
    requires mysql.connector.j;

    opens org.example.premierleague to javafx.fxml;
    opens org.example.premierleague.controllers to javafx.fxml;

    exports org.example.premierleague;
}
