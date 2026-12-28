package pe.saly.cleanfixture.ok.billing.infrastructure.adapter.out;

import pe.saly.cleanfixture.ok.orders.application.port.in.PlaceOrder;

/** billing depends on orders, and orders does not depend on billing: no cycle. */
public class OrdersClient {

    private final PlaceOrder placeOrder;

    OrdersClient(PlaceOrder placeOrder) {
        this.placeOrder = placeOrder;
    }

    public void reorder(String id) {
        placeOrder.place(id);
    }
}
