package org.example.storageexplorer.controller;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import org.example.storageexplorer.composite.DirectoryNode;
import org.example.storageexplorer.exception.StorageException;
import org.example.storageexplorer.leaf.DocumentNode;
import org.example.storageexplorer.node.StorageEntry;

import java.util.ResourceBundle;

public class ExplorerController {

    @FXML private TreeView<StorageEntry> fsTree;
    @FXML private Label totalSizeLabel;
    @FXML private TextField nameInput;
    @FXML private TextField sizeInput;
    @FXML private HBox sizeRow;
    @FXML private ToggleGroup itemTypeGroup;
    @FXML private RadioButton fileOption;
    @FXML private RadioButton folderOption;
    @FXML private TextArea logOutput;
    @FXML private Button addBtn;
    @FXML private Button deleteBtn;

    private ResourceBundle bundle;

    @FXML
    public void initialize() {
        bundle = ResourceBundle.getBundle("org.example.storageexplorer.messages");

        addBtn.setText(bundle.getString("btn.add"));
        deleteBtn.setText(bundle.getString("btn.delete"));
        fileOption.setText(bundle.getString("radio.file"));
        folderOption.setText(bundle.getString("radio.folder"));

        itemTypeGroup.selectedToggleProperty().addListener((obs, oldVal, newVal) -> {
            sizeRow.setVisible(newVal == fileOption);
            sizeRow.setManaged(newVal == fileOption);
        });

        initDefaultStructure();

        fsTree.setCellFactory(tv -> new TreeCell<>() {
            @Override
            protected void updateItem(StorageEntry entry, boolean empty) {
                super.updateItem(entry, empty);
                setText(empty || entry == null ? null : entry.toViewString());
            }
        });
    }

    /** Формирует демонстрационную структуру хранилища при запуске */
    private void initDefaultStructure() {
        DirectoryNode root = new DirectoryNode("Рабочий диск");

        DirectoryNode workFiles = new DirectoryNode("Рабочие файлы");
        workFiles.insert(new DocumentNode("презентация.pptx", 890_000));
        workFiles.insert(new DocumentNode("таблица.xlsx",     156_000));
        workFiles.insert(new DocumentNode("инструкция.pdf", 3_200_000));

        DirectoryNode music = new DirectoryNode("Музыка");
        music.insert(new DocumentNode("альбом1.mp3", 8_500_000));
        music.insert(new DocumentNode("плейлист.m3u",     1_024));

        DirectoryNode archives = new DirectoryNode("Архивы");
        DirectoryNode springApp = new DirectoryNode("spring-app");
        springApp.insert(new DocumentNode("build.gradle",    3_072));
        springApp.insert(new DocumentNode("settings.gradle", 1_024));
        archives.insert(springApp);

        root.insert(workFiles);
        root.insert(music);
        root.insert(archives);
        root.insert(new DocumentNode("desktop.ini", 128));

        TreeItem<StorageEntry> rootNode = wrapAsNode(root);
        rootNode.setExpanded(true);
        fsTree.setRoot(rootNode);
        syncSizeLabel();

        fsTree.getSelectionModel().selectedItemProperty().addListener(
                (obs, old, newVal) -> syncSizeLabel()
        );
    }

    /** Рекурсивно оборачивает StorageEntry в TreeItem */
    private TreeItem<StorageEntry> wrapAsNode(StorageEntry entry) {
        TreeItem<StorageEntry> node = new TreeItem<>(entry);
        node.setExpanded(true);
        if (entry instanceof DirectoryNode dir) {
            for (StorageEntry child : dir.listContents()) {
                node.getChildren().add(wrapAsNode(child));
            }
        }
        return node;
    }

    @FXML
    public void handleInsert() {
        String entryName = nameInput.getText().trim();
        if (entryName.isEmpty()) {
            alertUser(bundle.getString("error.emptyName"));
            return;
        }

        TreeItem<StorageEntry> selected = fsTree.getSelectionModel().getSelectedItem();
        TreeItem<StorageEntry> target = resolveTargetDir(selected);

        if (target == null) {
            alertUser(bundle.getString("error.selectFolder"));
            return;
        }

        DirectoryNode targetDir = (DirectoryNode) target.getValue();

        try {
            StorageEntry newEntry;
            if (fileOption.isSelected()) {
                long bytes = readSizeInput();
                newEntry = new DocumentNode(entryName, bytes);
            } else {
                newEntry = new DirectoryNode(entryName);
            }

            targetDir.insert(newEntry);
            target.getChildren().add(wrapAsNode(newEntry));
            target.setExpanded(true);

            reloadTree();
            writeLog(bundle.getString("log.added") + ": " + newEntry.toViewString()
                    + " → " + targetDir.getLabel());
            nameInput.clear();
            sizeInput.clear();

        } catch (StorageException ex) {
            alertUser(ex.getMessage());
            writeLog(bundle.getString("log.error") + ": " + ex.getMessage());
        }
    }

    @FXML
    public void handleEject() {
        TreeItem<StorageEntry> selected = fsTree.getSelectionModel().getSelectedItem();
        if (selected == null || selected.getParent() == null) {
            alertUser(bundle.getString("error.selectItem"));
            return;
        }

        TreeItem<StorageEntry> parentNode = selected.getParent();
        DirectoryNode parentDir = (DirectoryNode) parentNode.getValue();
        StorageEntry toRemove = selected.getValue();

        try {
            parentDir.eject(toRemove.getLabel());
            parentNode.getChildren().remove(selected);
            reloadTree();
            writeLog(bundle.getString("log.deleted") + ": " + toRemove.toViewString());
        } catch (StorageException ex) {
            alertUser(ex.getMessage());
        }
    }

    /** Находит ближайший каталог — выбранный элемент или его родитель */
    private TreeItem<StorageEntry> resolveTargetDir(TreeItem<StorageEntry> item) {
        if (item == null) return fsTree.getRoot();
        if (item.getValue().isContainer()) return item;
        return item.getParent();
    }

    /** Считывает значение размера из поля ввода */
    private long readSizeInput() {
        String raw = sizeInput.getText().trim();
        if (raw.isEmpty()) return 0;
        try {
            long val = Long.parseLong(raw);
            if (val < 0) throw new StorageException(bundle.getString("error.negativeSize"));
            return val;
        } catch (NumberFormatException ex) {
            throw new StorageException(bundle.getString("error.invalidSize"));
        }
    }

    /** Перестраивает дерево для отражения актуальных размеров */
    private void reloadTree() {
        StorageEntry rootEntry = fsTree.getRoot().getValue();
        TreeItem<StorageEntry> rebuilt = wrapAsNode(rootEntry);
        rebuilt.setExpanded(true);
        fsTree.setRoot(rebuilt);
        syncSizeLabel();
    }

    private void syncSizeLabel() {
        if (fsTree.getRoot() != null) {
            long total = fsTree.getRoot().getValue().computeBytes();
            totalSizeLabel.setText(bundle.getString("label.total") + ": "
                    + DocumentNode.humanReadableSize(total));
        }
    }

    private void writeLog(String message) {
        logOutput.appendText(message + "\n");
    }

    private void alertUser(String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle(bundle.getString("dialog.warning"));
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
