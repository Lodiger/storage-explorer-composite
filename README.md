# Storage Explorer — Composite Pattern

Лабораторная работа №2 — паттерн Компоновщик (Composite).  
JavaFX-приложение для визуального управления иерархической структурой хранилища.
Демонстрирует применение паттерна проектирования **Компоновщик (Composite)**.

---

## Содержание

1. [Описание](#описание)
2. [Функционал](#функционал)
3. [Архитектура](#архитектура)
4. [Диаграммы](#диаграммы)
5. [Запуск](#запуск)
6. [Тесты](#тесты)

---

## Описание

Приложение визуализирует иерархическую файловую систему.
Паттерн **Компоновщик** позволяет работать с файлами и папками через единый интерфейс `StorageEntry` — клиентский код не различает лист (`DocumentNode`) и контейнер (`DirectoryNode`).

---

## Функционал

- Просмотр дерева файловой системы в реальном времени
- Добавление документов (`DocumentNode`) в выбранный каталог
- Добавление вложенных каталогов (`DirectoryNode`)
- Удаление любой записи из дерева
- Рекурсивный подсчёт суммарного объёма хранилища
- Журнал операций (лог событий)
- Локализованный интерфейс через `messages.properties`
- Обработка ошибок с информативными диалогами

---

## Архитектура

```
storage-explorer-composite/
├── src/main/java/org/example/storageexplorer/
│   ├── node/         StorageEntry.java       — компонент (интерфейс)
│   ├── leaf/         DocumentNode.java       — лист (документ)
│   ├── composite/    DirectoryNode.java      — контейнер (каталог)
│   ├── controller/   ExplorerController.java — JavaFX-контроллер
│   ├── exception/    StorageException.java   — доменное исключение
│   └──               StorageExplorerApp.java — точка входа
├── src/main/resources/org/example/storageexplorer/
│   ├── explorer-view.fxml                   — разметка интерфейса
│   └── messages.properties                  — строки локализации
└── src/test/...      StorageEntryTest.java   — JUnit 5 тесты
```

| Слой | Классы | Роль |
|------|--------|------|
| **Интерфейс (Component)** | `StorageEntry` | Единый контракт: `getLabel()`, `computeBytes()`, `isContainer()` |
| **Лист (Leaf)** | `DocumentNode` | Файл с именем и размером в байтах |
| **Контейнер (Composite)** | `DirectoryNode` | Папка, хранящая список `StorageEntry`; делегирует `computeBytes()` дочерним элементам |
| **Исключение** | `StorageException` | Доменная `RuntimeException` для некорректных операций |
| **Представление** | `ExplorerController`, `explorer-view.fxml` | JavaFX UI: дерево, форма, лог |
| **Ресурсы** | `messages.properties` | Все строки интерфейса вынесены из кода |

---

## Диаграммы

### Диаграмма классов

```mermaid
classDiagram
    class StorageEntry {
        <<interface>>
        +getLabel() String
        +computeBytes() long
        +toViewString() String
        +isContainer() boolean
    }

    class DocumentNode {
        -String label
        -long byteCount
        +DocumentNode(String, long)
        +getLabel() String
        +computeBytes() long
        +toViewString() String
        +isContainer() boolean
        +humanReadableSize(long)$ String
    }

    class DirectoryNode {
        -String label
        -List~StorageEntry~ contents
        +DirectoryNode(String)
        +insert(StorageEntry)
        +eject(String)
        +listContents() List~StorageEntry~
        +getLabel() String
        +computeBytes() long
        +toViewString() String
        +isContainer() boolean
    }

    class StorageException {
        +StorageException(String)
        +StorageException(String, Throwable)
    }

    class ExplorerController {
        -TreeView~StorageEntry~ fsTree
        -Label totalSizeLabel
        -TextField nameInput
        -TextField sizeInput
        +configure()
        -initDefaultStructure()
        -wrapAsNode(StorageEntry) TreeItem
        +handleInsert()
        +handleEject()
        -resolveTargetDir(TreeItem) TreeItem
        -readSizeInput() long
        -reloadTree()
        -syncSizeLabel()
        -writeLog(String)
        -alertUser(String)
    }

    StorageEntry <|.. DocumentNode : implements
    StorageEntry <|.. DirectoryNode : implements
    DirectoryNode o-- StorageEntry : contents
    DocumentNode  ..> StorageException : throws
    DirectoryNode ..> StorageException : throws
    ExplorerController --> StorageEntry : uses
    ExplorerController --> DirectoryNode : creates
    ExplorerController --> DocumentNode  : creates
```

---

### Диаграмма вариантов использования

```mermaid
flowchart LR
    Actor(["👤 Пользователь"])

    subgraph UC["Storage Explorer"]
        UC1["Просмотр дерева хранилища"]
        UC2["Добавить документ"]
        UC3["Добавить каталог"]
        UC4["Удалить запись"]
        UC5["Просмотр суммарного объёма"]
        UC6["Просмотр журнала событий"]
    end

    Actor --> UC1
    Actor --> UC2
    Actor --> UC3
    Actor --> UC4
    Actor --> UC5
    Actor --> UC6

    UC2 -->|«include»| UC1
    UC3 -->|«include»| UC1
    UC4 -->|«include»| UC1
    UC5 -->|«include»| UC1
```

---

### Диаграмма компонентов (контекст)

```mermaid
graph TB
    subgraph UI["Слой представления (JavaFX)"]
        FXML["explorer-view.fxml"]
        CTRL["ExplorerController"]
    end

    subgraph Domain["Доменный слой (Composite)"]
        ITF["&lt;&lt;interface&gt;&gt;\nStorageEntry"]
        DOC["DocumentNode\n(Лист)"]
        DIR["DirectoryNode\n(Контейнер)"]
        EXC["StorageException"]
    end

    subgraph Infra["Инфраструктура"]
        PROPS["messages.properties"]
        APP["StorageExplorerApp"]
    end

    APP --> FXML
    FXML --> CTRL
    CTRL --> DIR
    CTRL --> DOC
    DIR  --> ITF
    DOC  --> ITF
    DIR  --> EXC
    DOC  --> EXC
    CTRL --> PROPS
```

---

### Диаграмма последовательности — добавление документа

```mermaid
sequenceDiagram
    actor User as Пользователь
    participant UI as ExplorerController
    participant Dir as DirectoryNode
    participant Doc as DocumentNode

    User ->> UI: Вводит имя и размер, нажимает "Добавить запись"
    UI   ->> UI: handleInsert()
    UI   ->> UI: resolveTargetDir() → целевой DirectoryNode
    UI   ->> Doc: new DocumentNode(label, byteCount)
    alt Имя пустое или размер отрицательный
        Doc -->> UI: StorageException
        UI  -->> User: alertUser("Ошибка")
    else Данные корректны
        Doc -->> UI: DocumentNode
        UI  ->> Dir: insert(DocumentNode)
        alt Имя уже существует
            Dir -->> UI: StorageException
            UI  -->> User: alertUser("Уже существует")
        else OK
            Dir -->> UI: void
            UI  ->> UI: reloadTree() + syncSizeLabel()
            UI  ->> UI: writeLog("Добавлено: ...")
            UI  -->> User: Дерево обновлено
        end
    end
```

---

## Запуск

```bash
mvn javafx:run
```

---

## Тесты

```bash
mvn test
```

Тест-класс `StorageEntryTest` покрывает:

| Группа | Тесты |
|--------|-------|
| `computeBytes()` | файл, пустая папка, сумма, рекурсия |
| Исключения `DocumentNode` | пустое имя, `null` имя, отрицательный размер |
| Исключения `DirectoryNode` | пустое имя, добавление `null`, дубликат, удаление несуществующего |
| `isContainer()` | документ → `false`, каталог → `true` |

**Критерии покрытия:**

- Индивидуальный дизайн
- Обработка исключений в `DirectoryNode` и `DocumentNode`
- Использование ресурсного файла `messages.properties`
- Unit-тесты (JUnit 5)
- Паттерн Компоновщик: единый интерфейс `StorageEntry` для документа и каталога
