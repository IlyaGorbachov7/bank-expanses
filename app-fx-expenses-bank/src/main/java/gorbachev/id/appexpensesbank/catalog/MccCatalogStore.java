package gorbachev.id.appexpensesbank.catalog;

import com.fasterxml.jackson.databind.ObjectMapper;
import gorbachev.id.core.model.ItemRecordCost;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Collectors;

public class MccCatalogStore {

    private final ObjectMapper mapper = new ObjectMapper();
    private final Path catalogFile;
    private final Path collectionsFile;

    private MccCatalogData catalog = new MccCatalogData();
    private MccCollectionsData collections = new MccCollectionsData();

    public MccCatalogStore(Path catalogFile, Path collectionsFile) {
        this.catalogFile = catalogFile;
        this.collectionsFile = collectionsFile;
    }

    public void load() {
        catalog = read(catalogFile, MccCatalogData.class, new MccCatalogData());
        collections = read(collectionsFile, MccCollectionsData.class, new MccCollectionsData());
    }

    private <T> T read(Path file, Class<T> clazz, T fallback) {
        try {
            if (Files.notExists(file)) return fallback;
            String json = Files.readString(file, StandardCharsets.UTF_8);
            if (json.isBlank()) return fallback;
            T value = mapper.readValue(json, clazz);
            return value == null ? fallback : value;
        } catch (IOException e) {
            e.printStackTrace();
            return fallback;
        }
    }

    private void write(Path file, Object data) {
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, mapper.writeValueAsString(data), StandardCharsets.UTF_8);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void saveCatalog() {
        write(catalogFile, catalog);
    }

    public void saveCollections() {
        write(collectionsFile, collections);
    }

    public List<CatalogEntry> getCatalogEntries() {
        return catalog.getEntries();
    }

    public boolean mergeDiscovered(Collection<ItemRecordCost> ops) {
        Set<String> existing = catalog.getEntries().stream()
                .map(CatalogEntry::key)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        boolean changed = false;
        for (ItemRecordCost op : ops) {
            String key = CatalogEntry.keyOf(op.getOperationMcc(), op.getOperationPlace());
            if (existing.add(key)) {
                catalog.getEntries().add(new CatalogEntry(op.getOperationMcc(), op.getOperationPlace()));
                changed = true;
            }
        }
        if (changed) saveCatalog();
        return changed;
    }

    public List<MccCollection> getCollections() {
        return collections.getCollections();
    }

    public Set<String> getActiveNames() {
        return new LinkedHashSet<>(collections.getActiveNames());
    }

    public void setActiveNames(Collection<String> names) {
        collections.setActiveNames(new ArrayList<>(new LinkedHashSet<>(names)));
        saveCollections();
    }

    public Optional<MccCollection> findCollection(String name) {
        return getCollections().stream().filter(c -> Objects.equals(c.getName(), name)).findFirst();
    }

    public boolean addCollection(MccCollection collection) {
        if (findCollection(collection.getName()).isPresent()) return false;
        getCollections().add(collection);
        saveCollections();
        return true;
    }

    public void updateCollection(String oldName, MccCollection updated) {
        List<MccCollection> list = getCollections();
        for (int i = 0; i < list.size(); i++) {
            if (Objects.equals(list.get(i).getName(), oldName)) {
                list.set(i, updated);
                break;
            }
        }
        List<String> active = collections.getActiveNames();
        int idx = active.indexOf(oldName);
        if (idx >= 0) active.set(idx, updated.getName());
        saveCollections();
    }

    public void deleteCollection(String name) {
        getCollections().removeIf(c -> Objects.equals(c.getName(), name));
        collections.getActiveNames().remove(name);
        saveCollections();
    }

    public MccCollection copyCollection(String name, String newName) {
        MccCollection src = findCollection(name).orElse(null);
        if (src == null) return null;
        MccCollection copy = new MccCollection(newName, new ArrayList<>(src.getEntries()));
        addCollection(copy);
        return copy;
    }

    public Set<String> activeKeyUnion() {
        Set<String> active = getActiveNames();
        return getCollections().stream()
                .filter(c -> active.contains(c.getName()))
                .flatMap(c -> c.getEntries().stream())
                .map(CatalogEntry::key)
                .collect(Collectors.toSet());
    }

    public List<ItemRecordCost> filterByActive(Collection<ItemRecordCost> ops) {
        Set<String> keys = activeKeyUnion();
        if (keys.isEmpty()) return new ArrayList<>(ops);
        return ops.stream()
                .filter(op -> keys.contains(CatalogEntry.keyOf(op.getOperationMcc(), op.getOperationPlace())))
                .collect(Collectors.toList());
    }

    public Map<CatalogEntry, List<String>> intersectingEntries() {
        Set<String> active = getActiveNames();
        Map<String, List<String>> keyToCollections = new LinkedHashMap<>();
        for (MccCollection c : getCollections()) {
            if (!active.contains(c.getName())) continue;
            for (CatalogEntry e : c.getEntries()) {
                keyToCollections.computeIfAbsent(e.key(), k -> new ArrayList<>()).add(c.getName());
            }
        }
        Map<CatalogEntry, List<String>> result = new LinkedHashMap<>();
        for (CatalogEntry e : catalog.getEntries()) {
            List<String> owners = keyToCollections.get(e.key());
            if (owners != null && owners.size() > 1) result.put(e, owners);
        }
        return result;
    }
}
