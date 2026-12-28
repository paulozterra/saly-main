package pe.saly.cleanfixture.ok.orders.infrastructure.adapter.out;

import java.util.ArrayList;
import java.util.List;
import pe.saly.cleanfixture.ok.orders.application.port.out.OrderStore;

public class MemoryOrderStore implements OrderStore {

    private final List<String> saved = new ArrayList<>();

    @Override
    public void save(String id) {
        saved.add(id);
    }
}
