package com.example.testfondos.testfondos.model;

public record Fund(
        String id,
        String name,
        Long minAmount,
        String category
) {}
