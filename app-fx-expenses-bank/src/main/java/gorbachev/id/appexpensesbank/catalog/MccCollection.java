package gorbachev.id.appexpensesbank.catalog;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
public class MccCollection {

    private String name;
    private List<CatalogEntry> entries = new ArrayList<>();

    public Set<String> keys() {
        return entries.stream().map(CatalogEntry::key).collect(Collectors.toSet());
    }
}
