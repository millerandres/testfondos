package com.example.testfondos.testfondos.model;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiResponse(
        int statusCode,
        Map<String, String> headers,
        String body
) {}
