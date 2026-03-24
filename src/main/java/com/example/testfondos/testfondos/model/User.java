package com.example.testfondos.testfondos.model;

public record User(
        String id,
        Long balance,
        String notificationPreference, // "EMAIL" o "SMS"
        String contactInfo
) {}
