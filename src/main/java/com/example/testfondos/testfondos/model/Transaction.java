package com.example.testfondos.testfondos.model;

public record Transaction(
        String id,
        String userId,
        String fundId,
        String type, // "SUBSCRIBE" o "CANCEL"
        Long amount,
        Long timestamp
) {}
