package com.example.testfondos.testfondos.repository;

import com.example.testfondos.testfondos.exception.ResourceNotFoundException;
import com.example.testfondos.testfondos.model.Transaction;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryResponse;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class TransactionRepository {
    private final DynamoDbClient dynamoDbClient;
    private final String tableName;

    public TransactionRepository(DynamoDbClient dynamoDbClient, String tableName) {
        this.dynamoDbClient = dynamoDbClient;
        this.tableName = tableName;
    }

    public void save(Transaction transaction) {
        PutItemRequest request = PutItemRequest.builder()
                .tableName(tableName)
                .item(Map.of(
                        "transactionId", AttributeValue.builder().s(transaction.id()).build(),
                        "userId", AttributeValue.builder().s(transaction.userId()).build(),
                        "fundId", AttributeValue.builder().s(transaction.fundId()).build(),
                        "type", AttributeValue.builder().s(transaction.type()).build(),
                        "amount", AttributeValue.builder().n(String.valueOf(transaction.amount())).build(),
                        "timestamp", AttributeValue.builder().n(String.valueOf(transaction.timestamp())).build()
                ))
                .build();

        dynamoDbClient.putItem(request);
    }

    public Transaction getTransaction(String transactionId) {
        GetItemRequest request = GetItemRequest.builder()
                .tableName(tableName)
                .key(Map.of("transactionId", AttributeValue.builder().s(transactionId).build()))
                .build();

        GetItemResponse response = dynamoDbClient.getItem(request);

        if (response.item().isEmpty()) {
            throw new ResourceNotFoundException("Transacción con ID: " + transactionId);
        }

        return mapToTransaction(response.item());
    }

    public List<Transaction> getTransactionsByUser(String userId) {
        QueryRequest request = QueryRequest.builder()
                .tableName(tableName)
                .indexName("userId-index") // GSI para consultar por userId
                .keyConditionExpression("userId = :userId")
                .expressionAttributeValues(Map.of(
                        ":userId", AttributeValue.builder().s(userId).build()
                ))
                .build();

        QueryResponse response = dynamoDbClient.query(request);

        List<Transaction> transactions = new ArrayList<>();
        for (Map<String, AttributeValue> item : response.items()) {
            transactions.add(mapToTransaction(item));
        }

        return transactions;
    }

    private Transaction mapToTransaction(Map<String, AttributeValue> item) {
        return new Transaction(
                item.get("transactionId").s(),
                item.get("userId").s(),
                item.get("fundId").s(),
                item.get("type").s(),
                Long.parseLong(item.get("amount").n()),
                Long.parseLong(item.get("timestamp").n())
        );
    }
}
