package org.example.storageexplorer;

import org.example.storageexplorer.composite.DirectoryNode;
import org.example.storageexplorer.exception.StorageException;
import org.example.storageexplorer.leaf.DocumentNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StorageEntryTest {

    private DirectoryNode root;
    private DirectoryNode workDir;
    private DocumentNode doc1;
    private DocumentNode doc2;

    @BeforeEach
    void setUp() {
        root    = new DirectoryNode("root");
        workDir = new DirectoryNode("workDir");
        doc1    = new DocumentNode("readme.txt",  1024);
        doc2    = new DocumentNode("report.pdf",  2048);
    }

    // ─── computeBytes() ───────────────────────────────────────────────

    @Test
    @DisplayName("computeBytes документа возвращает точный объём")
    void testDocumentBytes() {
        assertEquals(1024, doc1.computeBytes());
    }

    @Test
    @DisplayName("computeBytes пустого каталога равен 0")
    void testEmptyDirectoryBytes() {
        assertEquals(0, workDir.computeBytes());
    }

    @Test
    @DisplayName("computeBytes каталога = сумма объёмов вложенных документов")
    void testDirectoryBytesSum() {
        workDir.insert(doc1);
        workDir.insert(doc2);
        assertEquals(1024 + 2048, workDir.computeBytes());
    }

    @Test
    @DisplayName("computeBytes рекурсивно учитывает вложенные каталоги")
    void testNestedDirectoryBytes() {
        workDir.insert(doc1);   // 1024
        workDir.insert(doc2);   // 2048
        root.insert(workDir);
        root.insert(new DocumentNode("extra.log", 512));
        // root = workDir(3072) + extra(512) = 3584
        assertEquals(3584, root.computeBytes());
    }

    // ─── Исключения: DocumentNode ─────────────────────────────────────

    @Test
    @DisplayName("DocumentNode: пустое имя → StorageException")
    void testDocumentEmptyLabel() {
        assertThrows(StorageException.class, () -> new DocumentNode("", 100));
    }

    @Test
    @DisplayName("DocumentNode: null имя → StorageException")
    void testDocumentNullLabel() {
        assertThrows(StorageException.class, () -> new DocumentNode(null, 100));
    }

    @Test
    @DisplayName("DocumentNode: отрицательный размер → StorageException")
    void testDocumentNegativeBytes() {
        StorageException ex = assertThrows(
                StorageException.class,
                () -> new DocumentNode("file.txt", -1)
        );
        assertTrue(ex.getMessage().contains("отрицательным"));
    }

    // ─── Исключения: DirectoryNode ────────────────────────────────────

    @Test
    @DisplayName("DirectoryNode: пустое имя → StorageException")
    void testDirectoryEmptyLabel() {
        assertThrows(StorageException.class, () -> new DirectoryNode(""));
    }

    @Test
    @DisplayName("DirectoryNode: вставка null → StorageException")
    void testInsertNull() {
        StorageException ex = assertThrows(
                StorageException.class,
                () -> root.insert(null)
        );
        assertTrue(ex.getMessage().contains("null"));
    }

    @Test
    @DisplayName("DirectoryNode: конфликт имён → StorageException")
    void testInsertDuplicate() {
        root.insert(doc1);
        StorageException ex = assertThrows(
                StorageException.class,
                () -> root.insert(new DocumentNode("readme.txt", 500))
        );
        assertTrue(ex.getMessage().contains("уже существует"));
    }

    @Test
    @DisplayName("DirectoryNode: извлечение несуществующей записи → StorageException")
    void testEjectNotFound() {
        StorageException ex = assertThrows(
                StorageException.class,
                () -> root.eject("ghost.tmp")
        );
        assertTrue(ex.getMessage().contains("не найдена"));
    }

    @Test
    @DisplayName("DirectoryNode: успешное извлечение уменьшает объём")
    void testEjectUpdatesBytes() {
        root.insert(doc1); // 1024
        root.insert(doc2); // 2048
        root.eject("readme.txt");
        assertEquals(2048, root.computeBytes());
    }

    // ─── isContainer() ────────────────────────────────────────────────

    @Test
    @DisplayName("DocumentNode.isContainer() возвращает false")
    void testDocumentIsNotContainer() {
        assertFalse(doc1.isContainer());
    }

    @Test
    @DisplayName("DirectoryNode.isContainer() возвращает true")
    void testDirectoryIsContainer() {
        assertTrue(root.isContainer());
    }
}
