package pe.saly.cleanfixture.fieldinject.orders.infrastructure;

import jakarta.inject.Inject;
import pe.saly.cleanfixture.fieldinject.orders.application.port.in.PlaceOrder;

/** Bad: the dependency is injected into a field. */
public class OrderResource {

    @Inject
    PlaceOrder placeOrder;

    public void post(String id) {
        placeOrder.place(id);
    }
}
