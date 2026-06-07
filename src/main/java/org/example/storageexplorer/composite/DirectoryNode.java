package org.example.storageexplorer.composite;

import org.example.storageexplorer.exception.StorageException;
import org.example.storageexplorer.leaf.DocumentNode;
import org.example.storageexplorer.node.StorageEntry;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Контейнер паттерна Компоновщик — каталог.
 * Может содержать документы (листья) и другие каталоги (контейнеры).
 */
public class DirectoryNode implements StorageEntry {

    private final String label;
    private final List<StorageEntry> contents = new ArrayList<>();

    public DirectoryNode(String label) {
        if (label == null || label.isBlank()) {
            throw new StorageException("Имя каталога не может быть пустым");
        }
        this.label = label;
    }

    /**
     * Вставляет запись в каталог.
     * @throws StorageException если запись null или с таким именем уже существует
     */
    public void insert(StorageEntry entry) {
        if (entry == null) {
            throw new StorageException("Нельзя вставить null в каталог \"" + label + "\"");
        }
        boolean conflict = contents.stream()
                .anyMatch(e -> e.getLabel().equalsIgnoreCase(entry.getLabel()));
        if (conflict) {
            throw new StorageException(
                "Запись с именем \"" + entry.getLabel() + "\" уже существует в каталоге \"" + label + "\""
            );
        }
        contents.add(entry);
    }

    /**
     * Извлекает запись по имени из каталога.
     * @throws StorageException если запись не найдена
     */
    public void eject(String entryLabel) {
        boolean ejected = contents.removeIf(
                e -> e.getLabel().equalsIgnoreCase(entryLabel)
        );
        if (!ejected) {
            throw new StorageException(
                "Запись \"" + entryLabel + "\" не найдена в каталоге \"" + label + "\""
            );
        }
    }

    /** Возвращает неизменяемый список содержимого каталога */
    public List<StorageEntry> listContents() {
        return Collections.unmodifiableList(contents);
    }

    @Override
    public String getLabel() {
        return label;
    }

    /** Рекурсивно вычисляет суммарный объём всех документов в каталоге */
    @Override
    public long computeBytes() {
        return contents.stream()
                .mapToLong(StorageEntry::computeBytes)
                .sum();
    }

    @Override
    public String toViewString() {
        return "🗂️ " + label + "  [" + DocumentNode.humanReadableSize(computeBytes()) + "]";
    }

    @Override
    public boolean isContainer() {
        return true;
    }
}
