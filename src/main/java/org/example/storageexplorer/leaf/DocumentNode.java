package org.example.storageexplorer.leaf;

import org.example.storageexplorer.exception.StorageException;
import org.example.storageexplorer.node.StorageEntry;

/**
 * Лист паттерна Компоновщик — отдельный документ.
 * Не может содержать вложенных записей.
 */
public class DocumentNode implements StorageEntry {

    private final String label;
    private final long byteCount;

    public DocumentNode(String label, long byteCount) {
        if (label == null || label.isBlank()) {
            throw new StorageException("Имя документа не может быть пустым");
        }
        if (byteCount < 0) {
            throw new StorageException("Размер документа не может быть отрицательным: " + byteCount);
        }
        this.label = label;
        this.byteCount = byteCount;
    }

    @Override
    public String getLabel() {
        return label;
    }

    @Override
    public long computeBytes() {
        return byteCount;
    }

    @Override
    public String toViewString() {
        return "📃 " + label + "  [" + humanReadableSize(byteCount) + "]";
    }

    @Override
    public boolean isContainer() {
        return false;
    }

    /** Преобразует байты в читаемый формат */
    public static String humanReadableSize(long bytes) {
        if (bytes < 1024)        return bytes + " B";
        if (bytes < 1024 * 1024) return String.format("%.1f KB", bytes / 1024.0);
        return String.format("%.1f MB", bytes / (1024.0 * 1024));
    }
}
