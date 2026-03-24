package com.example.testfondos.testfondos.repository;


import com.example.testfondos.testfondos.model.User;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;
import java.util.Map;

public class UserRepository {
    private final DynamoDbClient dynamoDbClient;
    private final String tableName;

    public UserRepository(DynamoDbClient dynamoDbClient, String tableName) {
        this.dynamoDbClient = dynamoDbClient;
        this.tableName = tableName;
    }

    public User getUser(String userId) {
        GetItemRequest request = GetItemRequest.builder()
                .tableName(tableName)
                .key(Map.of("userId", AttributeValue.builder().s(userId).build()))
                .build();

        GetItemResponse response = dynamoDbClient.getItem(request);
        if (response.item().isEmpty()) {
            // En un caso real, podrías crear el usuario aquí con saldo inicial si no existe
            throw new com.example.testfondos.testfondos.exception.ResourceNotFoundException("Usuario");
        }

        // Mapeo manual simple para el ejemplo
        var item = response.item();
        return new User(
                userId,
                Long.parseLong(item.get("balance").n()),
                item.get("notificationPreference").s(),
                item.get("contactInfo").s()
        );
    }

    public void updateBalance(String userId, long newBalance) {
        UpdateItemRequest request = UpdateItemRequest.builder()
                .tableName(tableName)
                .key(Map.of("userId", AttributeValue.builder().s(userId).build()))
                .updateExpression("SET balance = :val")
                .expressionAttributeValues(Map.of(":val", AttributeValue.builder().n(String.valueOf(newBalance)).build()))
                .build();

        dynamoDbClient.updateItem(request);
    }
}
