package pe.saly.cleanfixture.cycle.sales.infrastructure.adapter.out;

import pe.saly.cleanfixture.cycle.stock.application.port.in.Reserve;

/** Bad, with StockClient's twin in stock: sales depends on stock and stock on sales. */
public class StockClient {

    private final Reserve reserve;

    StockClient(Reserve reserve) {
        this.reserve = reserve;
    }

    public void reserve(String item) {
        reserve.reserve(item);
    }
}
