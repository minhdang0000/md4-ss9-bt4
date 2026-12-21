package com.example.pharmacyservice.service;

import com.example.pharmacyservice.model.dto.StockCheckResponse;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
@Slf4j
public class WarehouseClientService {

    private final RestClient restClient;
    private final Map<String, Integer> localStockCache = new ConcurrentHashMap<>(Map.of(
            "PARA500", 50,
            "AMOX500", 30
    ));

    @Value("${app.warehouse-url:http://localhost:8082}")
    private String warehouseUrl;

    public WarehouseClientService(RestClient.Builder builder) {
        this.restClient = builder.build();
    }

    @CircuitBreaker(name = "warehouseCB", fallbackMethod = "checkWarehouseFallback")
    public StockCheckResponse checkStock(String medicineCode, int quantity) {
        StockCheckResponse response = restClient.get()
                .uri(warehouseUrl + "/api/v1/stock?code={code}&qty={qty}", medicineCode, quantity)
                .retrieve()
                .body(StockCheckResponse.class);

        if (response == null) {
            throw new IllegalStateException("Empty response from warehouse-service");
        }
        response.setSource("WAREHOUSE_SERVICE");
        return response;
    }

    public StockCheckResponse checkWarehouseFallback(String medicineCode, int quantity, Exception e) {
        log.warn("warehouseCB fallback for medicine={}, qty={}, reason={}", medicineCode, quantity, e.getMessage());
        int localQty = localStockCache.getOrDefault(medicineCode, 20);
        boolean canSellLocally = localQty >= quantity;

        return StockCheckResponse.builder()
                .medicineCode(medicineCode)
                .requestedQty(quantity)
                .localStock(localQty)
                .available(canSellLocally)
                .source("LOCAL_CACHE")
                .message("Không thể kết nối kho tổng. Hệ thống sẽ sử dụng dữ liệu tồn kho cục bộ để tiếp tục giao dịch")
                .build();
    }
}
