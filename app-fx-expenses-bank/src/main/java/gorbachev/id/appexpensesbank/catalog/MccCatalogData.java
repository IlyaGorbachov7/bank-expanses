package gorbachev.id.appexpensesbank.catalog;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@NoArgsConstructor
@Getter
@Setter
public class MccCatalogData {

    private List<CatalogEntry> entries = new ArrayList<>();
}
