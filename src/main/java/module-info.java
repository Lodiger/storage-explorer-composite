module org.example.storageexplorer {
    requires javafx.controls;
    requires javafx.fxml;

    opens org.example.storageexplorer to javafx.fxml;
    opens org.example.storageexplorer.controller to javafx.fxml;
    opens org.example.storageexplorer.node to javafx.base;
    opens org.example.storageexplorer.composite to javafx.base;
    opens org.example.storageexplorer.leaf to javafx.base;

    exports org.example.storageexplorer;
}
