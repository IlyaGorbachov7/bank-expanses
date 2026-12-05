package gorbachev.id.appexpensesbank.catalog;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Objects;

@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
public class CatalogEntry {

    private String mcc;
    private String place;

    public String key() {
        return (mcc == null ? "" : mcc) + "\u0000" + (place == null ? "" : place);
    }

    public static String keyOf(String mcc, String place) {
        return (mcc == null ? "" : mcc) + "\u0000" + (place == null ? "" : place);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CatalogEntry)) return false;
        return Objects.equals(key(), ((CatalogEntry) o).key());
    }

    @Override
    public int hashCode() {
        return Objects.hash(key());
    }
}
