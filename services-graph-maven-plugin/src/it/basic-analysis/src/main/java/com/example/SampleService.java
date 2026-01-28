package com.example;

import com.servicesgraph.annotations.UseCase;

public class SampleService {

    @UseCase("OrderCreation")
    public void createOrder() {
        processPayment();
    }

    private void processPayment() {
        // internal call
    }
}
