package pe.saly.cleanfixture.portimpl.orders.application;

import pe.saly.cleanfixture.portimpl.orders.application.port.out.OrderStore;

/** Bad: application implements its own out port; the adapter belongs in infrastructure. */
public class SqlOrderStore implements OrderStore {

    @Override
    public void save(String id) {
        // nothing to store in the example
    }
}
