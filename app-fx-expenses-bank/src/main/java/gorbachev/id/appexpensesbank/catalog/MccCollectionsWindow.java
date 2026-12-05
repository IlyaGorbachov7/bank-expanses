package gorbachev.id.appexpensesbank.catalog;

import gorbachev.id.appexpensesbank.Bootstrap;
import gorbachev.id.appexpensesbank.ThemeManager;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.CheckBoxTableCell;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.util.*;
import java.util.stream.Collectors;

public class MccCollectionsWindow {

    private final MccCatalogStore store = Bootstrap.getMccCatalogStore();
    private final Window owner;
    private final Runnable onDiagramRefresh;

    private Stage stage;
    private TableView<CollectionItem> collectionsTable;
    private final ObservableList<CollectionItem> collectionItems = FXCollections.observableArrayList();

    public MccCollectionsWindow(Window owner, Runnable onDiagramRefresh) {
        this.owner = owner;
        this.onDiagramRefresh = onDiagramRefresh;
    }

    public void show() {
        stage = new Stage();
        stage.setTitle("Каталог MCC и коллекции");
        stage.setMinWidth(720);
        stage.setMinHeight(560);
        if (owner != null) {
            stage.initOwner(owner);
        }
        stage.initModality(Modality.NONE);

        SplitPane splitPane = new SplitPane(buildCatalogSection(), buildCollectionsSection());
        splitPane.setOrientation(Orientation.VERTICAL);
        splitPane.setDividerPositions(0.72);
        refreshCollectionsList();

        Scene scene = new Scene(splitPane, 820, 720);
        ThemeManager.applyTo(scene);
        stage.setScene(scene);
        stage.show();
    }

    // ---------------------------------------------------------------- catalog

    private VBox buildCatalogSection() {
        Label title = new Label("Каталог MCC и мест операций (все обнаруженные)");
        title.setStyle("-fx-font-size: 13px; -fx-font-weight: bold;");

        TextField mccSearch = new TextField();
        mccSearch.setPromptText("Поиск по MCC");
        TextField placeSearch = new TextField();
        placeSearch.setPromptText("Поиск по месту");

        ObservableList<CatalogEntry> master =
                FXCollections.observableArrayList(store.getCatalogEntries());
        FilteredList<CatalogEntry> filtered = new FilteredList<>(master, e -> true);
        mccSearch.textProperty().addListener((o, a, b) -> applyCatalogFilter(filtered, mccSearch.getText(), placeSearch.getText()));
        placeSearch.textProperty().addListener((o, a, b) -> applyCatalogFilter(filtered, mccSearch.getText(), placeSearch.getText()));

        TableColumn<CatalogEntry, String> mccCol = new TableColumn<>("MCC код");
        mccCol.setCellValueFactory(new PropertyValueFactory<>("mcc"));
        TableColumn<CatalogEntry, String> placeCol = new TableColumn<>("Место операции");
        placeCol.setCellValueFactory(new PropertyValueFactory<>("place"));
        placeCol.setPrefWidth(320);

        TableView<CatalogEntry> catalogTable = new TableView<>(filtered);
        catalogTable.getColumns().addAll(mccCol, placeCol);
        catalogTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        catalogTable.setPlaceholder(new Label("Каталог пуст. Сначала сформируйте диаграмму по файлу выписки."));

        HBox searchRow = new HBox(10, mccSearch, placeSearch);
        searchRow.setPadding(new Insets(4, 0, 4, 0));
        HBox.setHgrow(mccSearch, Priority.ALWAYS);
        HBox.setHgrow(placeSearch, Priority.ALWAYS);

        VBox box = new VBox(4, title, searchRow, catalogTable);
        box.setPadding(new Insets(10));
        VBox.setVgrow(catalogTable, Priority.ALWAYS);
        return box;
    }

    private void applyCatalogFilter(FilteredList<CatalogEntry> list, String mccQuery, String placeQuery) {
        String m = mccQuery == null ? "" : mccQuery.trim().toLowerCase(Locale.ROOT);
        String p = placeQuery == null ? "" : placeQuery.trim().toLowerCase(Locale.ROOT);
        list.setPredicate(e -> (m.isEmpty() || (e.getMcc() != null && e.getMcc().toLowerCase(Locale.ROOT).contains(m)))
                && (p.isEmpty() || (e.getPlace() != null && e.getPlace().toLowerCase(Locale.ROOT).contains(p))));
    }

    // ------------------------------------------------------------ collections

    private VBox buildCollectionsSection() {
        Label title = new Label("Коллекции (отметьте активные — они участвуют в диаграмме)");
        title.setStyle("-fx-font-size: 13px; -fx-font-weight: bold;");

        TableColumn<CollectionItem, Boolean> activeCol = new TableColumn<>("В диаграмме");
        activeCol.setCellValueFactory(col -> col.getValue().activeProperty());
        activeCol.setCellFactory(CheckBoxTableCell.forTableColumn(activeCol));
        activeCol.setSortable(false);

        TableColumn<CollectionItem, String> nameCol = new TableColumn<>("Название");
        nameCol.setCellValueFactory(new PropertyValueFactory<>("name"));

        TableColumn<CollectionItem, Number> sizeCol = new TableColumn<>("MCC+мест");
        sizeCol.setCellValueFactory(new PropertyValueFactory<>("size"));
        sizeCol.setSortable(false);

        collectionsTable = new TableView<>(collectionItems);
        collectionsTable.getColumns().addAll(activeCol, nameCol, sizeCol);
        collectionsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        collectionsTable.setEditable(true);
        collectionsTable.setPlaceholder(new Label("Коллекций пока нет. Нажмите «Создать коллекцию»."));

        Button createBtn = new Button("Создать коллекцию");
        Button editBtn = new Button("Редактировать");
        Button deleteBtn = new Button("Удалить");
        Button copyBtn = new Button("Копировать");

        createBtn.setOnAction(e -> openSelectionStage(null, null));
        editBtn.setOnAction(e -> {
            CollectionItem sel = collectionsTable.getSelectionModel().getSelectedItem();
            if (sel == null) {
                warn("Выберите коллекцию для редактирования.");
                return;
            }
            openSelectionStage(sel.getName(), sel.getName());
        });
        copyBtn.setOnAction(e -> {
            CollectionItem sel = collectionsTable.getSelectionModel().getSelectedItem();
            if (sel == null) {
                warn("Выберите коллекцию для копирования.");
                return;
            }
            String newName = promptName("Копирование коллекции", "Новое имя копии:", sel.getName() + " (копия)");
            if (newName == null || newName.isBlank()) return;
            if (store.findCollection(newName.trim()).isPresent()) {
                warn("Коллекция с таким именем уже существует.");
                return;
            }
            store.copyCollection(sel.getName(), newName.trim());
            afterCollectionsChanged();
        });
        deleteBtn.setOnAction(e -> {
            CollectionItem sel = collectionsTable.getSelectionModel().getSelectedItem();
            if (sel == null) {
                warn("Выберите коллекцию для удаления.");
                return;
            }
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                    "Удалить коллекцию «" + sel.getName() + "»?", ButtonType.YES, ButtonType.NO);
            if (owner != null) confirm.initOwner(owner);
            if (confirm.showAndWait().orElse(ButtonType.NO) == ButtonType.YES) {
                store.deleteCollection(sel.getName());
                afterCollectionsChanged();
            }
        });

        HBox toolbar = new HBox(8, createBtn, editBtn, copyBtn, deleteBtn);
        toolbar.setPadding(new Insets(6, 0, 0, 0));

        VBox box = new VBox(4, title, toolbar, collectionsTable);
        box.setPadding(new Insets(0, 10, 10, 10));
        VBox.setVgrow(collectionsTable, Priority.ALWAYS);
        return box;
    }

    private void refreshCollectionsList() {
        Set<String> active = store.getActiveNames();
        collectionItems.setAll(store.getCollections().stream()
                .map(c -> new CollectionItem(c.getName(), c.getEntries().size(), active.contains(c.getName())))
                .collect(Collectors.toList()));
        for (CollectionItem item : collectionItems) {
            item.activeProperty().addListener((o, a, b) -> syncActiveAndRefresh());
        }
    }

    private void syncActiveAndRefresh() {
        List<String> active = collectionItems.stream()
                .filter(CollectionItem::isActive)
                .map(CollectionItem::getName)
                .collect(Collectors.toList());
        store.setActiveNames(active);
        warnAboutIntersections();
        if (onDiagramRefresh != null) {
            onDiagramRefresh.run();
        }
    }

    private void afterCollectionsChanged() {
        refreshCollectionsList();
        syncActiveAndRefresh();
    }

    private void warnAboutIntersections() {
        Map<CatalogEntry, List<String>> intersections = store.intersectingEntries();
        if (intersections.isEmpty()) return;
        String detail = intersections.entrySet().stream()
                .limit(15)
                .map(en -> "• " + safe(en.getKey().getMcc()) + " — " + safe(en.getKey().getPlace())
                        + "  [" + String.join(", ", en.getValue()) + "]")
                .collect(Collectors.joining("\n"));
        Alert alert = new Alert(Alert.AlertType.WARNING,
                "Один и тот же MCC+место входит в несколько выбранных коллекций.\n" +
                "Они объединяются и считаются ОДИН РАЗ (без двойного суммирования):\n\n" + detail,
                ButtonType.OK);
        alert.setTitle("Пересечение MCC в коллекциях");
        if (owner != null) alert.initOwner(owner);
        alert.showAndWait();
    }

    // ---------------------------------------- selection sub-window (create/edit)

    private void openSelectionStage(String editingName, String currentName) {
        Stage dialog = new Stage();
        dialog.setTitle(editingName == null ? "Новая коллекция — выберите MCC+место"
                : "Редактирование коллекции «" + editingName + "»");
        dialog.setMinWidth(680);
        dialog.setMinHeight(520);
        if (owner != null) {
            dialog.initOwner(owner);
        }
        dialog.initModality(Modality.WINDOW_MODAL);

        Set<String> preselected = new HashSet<>();
        if (editingName != null) {
            store.findCollection(editingName).ifPresent(c -> preselected.addAll(c.keys()));
        }

        ObservableList<EntryItem> master = FXCollections.observableArrayList(
                store.getCatalogEntries().stream()
                        .map(e -> new EntryItem(e, preselected.contains(e.key())))
                        .collect(Collectors.toList()));
        FilteredList<EntryItem> filtered = new FilteredList<>(master, e -> true);

        TextField mccSearch = new TextField();
        mccSearch.setPromptText("Поиск по MCC");
        TextField placeSearch = new TextField();
        placeSearch.setPromptText("Поиск по месту");
        mccSearch.textProperty().addListener((o, a, b) -> applyEntryFilter(filtered, mccSearch.getText(), placeSearch.getText()));
        placeSearch.textProperty().addListener((o, a, b) -> applyEntryFilter(filtered, mccSearch.getText(), placeSearch.getText()));

        TableColumn<EntryItem, Boolean> selCol = new TableColumn<>("✓");
        selCol.setCellValueFactory(col -> col.getValue().selectedProperty());
        selCol.setCellFactory(CheckBoxTableCell.forTableColumn(selCol));
        selCol.setSortable(false);

        TableColumn<EntryItem, String> mccCol = new TableColumn<>("MCC код");
        mccCol.setCellValueFactory(new PropertyValueFactory<>("mcc"));
        TableColumn<EntryItem, String> placeCol = new TableColumn<>("Место операции");
        placeCol.setCellValueFactory(new PropertyValueFactory<>("place"));
        placeCol.setPrefWidth(320);

        TableView<EntryItem> table = new TableView<>(filtered);
        table.getColumns().addAll(selCol, mccCol, placeCol);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setEditable(true);

        Button selectAllBtn = new Button("Выбрать все видимые");
        selectAllBtn.setOnAction(e -> filtered.forEach(item -> item.selectedProperty().set(true)));
        Button clearBtn = new Button("Снять все");
        clearBtn.setOnAction(e -> master.forEach(item -> item.selectedProperty().set(false)));

        Label counter = new Label();
        Runnable updateCounter = () -> {
            long n = master.stream().filter(EntryItem::isSelected).count();
            counter.setText("Выбрано: " + n);
        };
        master.forEach(item -> item.selectedProperty().addListener((o, a, b) -> updateCounter.run()));
        updateCounter.run();

        Button okBtn = new Button(editingName == null ? "Создать коллекцию" : "Сохранить");
        Button cancelBtn = new Button("Отмена");
        okBtn.setOnAction(e -> {
            List<CatalogEntry> chosen = master.stream()
                    .filter(EntryItem::isSelected)
                    .map(EntryItem::getEntry)
                    .collect(Collectors.toList());
            if (chosen.isEmpty()) {
                warn("Не выбрано ни одного MCC+место.");
                return;
            }
            if (editingName == null) {
                String name = promptName("Новая коллекция", "Имя коллекции:", "");
                if (name == null || name.isBlank()) return;
                name = name.trim();
                if (store.findCollection(name).isPresent()) {
                    warn("Коллекция с таким именем уже существует.");
                    return;
                }
                store.addCollection(new MccCollection(name, new ArrayList<>(chosen)));
            } else {
                String name = promptName("Редактирование коллекции", "Имя коллекции:", currentName);
                if (name == null || name.isBlank()) return;
                name = name.trim();
                if (!name.equals(editingName) && store.findCollection(name).isPresent()) {
                    warn("Коллекция с таким именем уже существует.");
                    return;
                }
                store.updateCollection(editingName, new MccCollection(name, new ArrayList<>(chosen)));
            }
            dialog.close();
            afterCollectionsChanged();
        });
        cancelBtn.setOnAction(e -> dialog.close());

        HBox searchRow = new HBox(10, mccSearch, placeSearch);
        HBox.setHgrow(mccSearch, Priority.ALWAYS);
        HBox.setHgrow(placeSearch, Priority.ALWAYS);
        searchRow.setPadding(new Insets(6, 0, 6, 0));

        HBox bottom = new HBox(8, selectAllBtn, clearBtn, counter, okBtn, cancelBtn);
        bottom.setPadding(new Insets(8, 0, 0, 0));
        HBox.setHgrow(counter, Priority.ALWAYS);

        VBox root = new VBox(4, new Label("Отметьте MCC+место, входящие в коллекцию:"), searchRow, table, bottom);
        root.setPadding(new Insets(10));
        VBox.setVgrow(table, Priority.ALWAYS);

        dialog.setScene(new Scene(root, 720, 560));
        ThemeManager.applyTo(dialog.getScene());
        dialog.show();
    }

    private void applyEntryFilter(FilteredList<EntryItem> list, String mccQuery, String placeQuery) {
        String m = mccQuery == null ? "" : mccQuery.trim().toLowerCase(Locale.ROOT);
        String p = placeQuery == null ? "" : placeQuery.trim().toLowerCase(Locale.ROOT);
        list.setPredicate(e -> (m.isEmpty() || (e.getMcc() != null && e.getMcc().toLowerCase(Locale.ROOT).contains(m)))
                && (p.isEmpty() || (e.getPlace() != null && e.getPlace().toLowerCase(Locale.ROOT).contains(p))));
    }

    // ---------------------------------------------------------------- helpers

    private String promptName(String title, String header, String defaultValue) {
        TextInputDialog dialog = new TextInputDialog(defaultValue);
        dialog.setTitle(title);
        dialog.setHeaderText(header);
        dialog.setContentText("Имя:");
        if (owner != null) dialog.initOwner(owner);
        return dialog.showAndWait().orElse(null);
    }

    private void warn(String text) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION, text, ButtonType.OK);
        if (owner != null) alert.initOwner(owner);
        alert.showAndWait();
    }

    private static String safe(String s) {
        return s == null || s.isBlank() ? "(без названия)" : s;
    }

    // ------------------------------------------------------------- row models

    public static class CollectionItem {
        private final SimpleStringProperty name = new SimpleStringProperty("");
        private final SimpleIntegerProperty size = new SimpleIntegerProperty(0);
        private final SimpleBooleanProperty active = new SimpleBooleanProperty(false);

        public CollectionItem(String name, int size, boolean active) {
            this.name.set(name);
            this.size.set(size);
            this.active.set(active);
        }

        public String getName() { return name.get(); }
        public SimpleStringProperty nameProperty() { return name; }
        public int getSize() { return size.get(); }
        public SimpleIntegerProperty sizeProperty() { return size; }
        public boolean isActive() { return active.get(); }
        public SimpleBooleanProperty activeProperty() { return active; }
    }

    public static class EntryItem {
        private final CatalogEntry entry;
        private final SimpleBooleanProperty selected;

        public EntryItem(CatalogEntry entry, boolean selected) {
            this.entry = entry;
            this.selected = new SimpleBooleanProperty(selected);
        }

        public CatalogEntry getEntry() { return entry; }
        public String getMcc() { return entry.getMcc(); }
        public String getPlace() { return entry.getPlace(); }
        public boolean isSelected() { return selected.get(); }
        public SimpleBooleanProperty selectedProperty() { return selected; }
    }
}
