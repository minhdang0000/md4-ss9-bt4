package com.example.pharmacyservice.model.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StockCheckResponse {

    private String medicineCode;

    private int requestedQty;
    private int localStock;
    private boolean available;

    private String source;

    private String message;
}