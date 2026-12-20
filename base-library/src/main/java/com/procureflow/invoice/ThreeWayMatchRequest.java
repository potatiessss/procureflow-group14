package com.procureflow.invoice;

import java.math.BigDecimal;

public record ThreeWayMatchRequest(
        Long goodsReceiptId,
        int poQuantity,
        BigDecimal poUnitPrice,
        int receivedQuantity
) {
}
