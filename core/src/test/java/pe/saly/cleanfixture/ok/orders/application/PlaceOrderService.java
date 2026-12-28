package pe.saly.cleanfixture.ok.orders.application;

import pe.saly.cleanfixture.ok.orders.application.port.in.PlaceOrder;
import pe.saly.cleanfixture.ok.orders.application.port.out.OrderStore;

/**
 * Constructor injection: the field is final and arrives through the constructor. No CDI annotation, so that the
 * Quarkus tests do not take the example as a bean.
 */
public class PlaceOrderService implements PlaceOrder {

    private final OrderStore store;

    PlaceOrderService(OrderStore store) {
        this.store = store;
    }

    @Override
    public void place(String id) {
        store.save(id);
    }
}
