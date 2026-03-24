package com.example.testfondos.testfondos.repository;

import com.example.testfondos.testfondos.exception.ResourceNotFoundException;
import com.example.testfondos.testfondos.model.Fund;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;

import java.util.Map;

public class FundRepository {
    private final DynamoDbClient dynamoDbClient;
    private final String tableName;

    public FundRepository(DynamoDbClient dynamoDbClient, String tableName) {
        this.dynamoDbClient = dynamoDbClient;
        this.tableName = tableName;
    }

    public Fund getFund(String fundId) {
        GetItemRequest request = GetItemRequest.builder()
                .tableName(tableName)
                .key(Map.of("fundId", AttributeValue.builder().s(fundId).build()))
                .build();

        GetItemResponse response = dynamoDbClient.getItem(request);

        if (response.item().isEmpty()) {
            throw new ResourceNotFoundException("Fondo con ID: " + fundId);
        }

        var item = response.item();
        return new Fund(
                item.get("fundId").s(),
                item.get("name").s(),
                Long.parseLong(item.get("minAmount").n()),
                item.get("category").s()
        );
    }

    public void saveFund(Fund fund) {
        PutItemRequest request = PutItemRequest.builder()
                .tableName(tableName)
                .item(Map.of(
                        "fundId", AttributeValue.builder().s(fund.id()).build(),
                        "name", AttributeValue.builder().s(fund.name()).build(),
                        "minAmount", AttributeValue.builder().n(String.valueOf(fund.minAmount())).build(),
                        "category", AttributeValue.builder().s(fund.category()).build()
                ))
                .build();

        dynamoDbClient.putItem(request);
    }
}
