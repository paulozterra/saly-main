package pe.saly.cleanfixture.cycle.stock.infrastructure.adapter.out;

import pe.saly.cleanfixture.cycle.sales.application.port.in.Sell;

/** Bad, with StockClient in sales: closes the cycle sales → stock → sales. */
public class SalesClient {

    private final Sell sell;

    SalesClient(Sell sell) {
        this.sell = sell;
    }

    public void sell(String item) {
        sell.sell(item);
    }
}
