package gorbachev.id.appexpensesbank.catalog;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@NoArgsConstructor
@Getter
@Setter
public class MccCollectionsData {

    private List<MccCollection> collections = new ArrayList<>();
    private List<String> activeNames = new ArrayList<>();
}
