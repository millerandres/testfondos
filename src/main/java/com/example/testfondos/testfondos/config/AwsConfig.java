package com.example.testfondos.testfondos.config;

import com.example.testfondos.testfondos.repository.*;
import com.example.testfondos.testfondos.service.InvestmentService;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.sns.SnsClient;

import java.net.URI;

public class AwsConfig {

    // Variables de entorno
    private static final String REGION = System.getenv("AWS_REGION");
    private static final String USERS_TABLE = System.getenv("USERS_TABLE");
    private static final String FUNDS_TABLE = System.getenv("FUNDS_TABLE");
    private static final String TRANSACTIONS_TABLE = System.getenv("TRANSACTIONS_TABLE");
    private static final String SNS_TOPIC_ARN = System.getenv("SNS_TOPIC_ARN");

    // Detectar si estamos en desarrollo local
    private static final boolean IS_LOCAL = System.getenv("AWS_SAM_LOCAL") != null
            || System.getProperty("sam.local") != null
            || "true".equalsIgnoreCase(System.getenv("LOCAL_MODE"));

    private static final DynamoDbClient dynamoClient;
    private static final SnsClient snsClient;

    static {
        if (IS_LOCAL) {
            // Configuración para DynamoDB Local
            dynamoClient = DynamoDbClient.builder()
                    .region(Region.US_EAST_1)
                    .endpointOverride(URI.create("http://host.docker.internal:5001"))
                    .credentialsProvider(StaticCredentialsProvider.create(
                            AwsBasicCredentials.create("dummy", "dummy")
                    ))
                    .build();

            // SNS no se usa realmente en local, pero creamos un cliente válido
            snsClient = SnsClient.builder()
                    .region(Region.US_EAST_1)
                    .endpointOverride(URI.create("http://host.docker.internal:5001"))
                    .credentialsProvider(StaticCredentialsProvider.create(
                            AwsBasicCredentials.create("dummy", "dummy")
                    ))
                    .build();
        } else {
            // Configuración para AWS real (producción)
            dynamoClient = DynamoDbClient.builder()
                    .region(Region.of(REGION != null ? REGION : "us-east-1"))
                    .build();

            snsClient = SnsClient.builder()
                    .region(Region.of(REGION != null ? REGION : "us-east-1"))
                    .build();
        }
    }

    public static InvestmentService getInvestmentService() {
        UserRepository userRepo = new UserRepository(dynamoClient, USERS_TABLE);
        FundRepository fundRepo = new FundRepository(dynamoClient, FUNDS_TABLE);
        TransactionRepository txRepo = new TransactionRepository(dynamoClient, TRANSACTIONS_TABLE);

        return new InvestmentService(userRepo, fundRepo, txRepo, snsClient, SNS_TOPIC_ARN);
    }
}