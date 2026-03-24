package com.example.testfondos.testfondos.service;


import com.example.testfondos.testfondos.exception.InsufficientFundsException;
import com.example.testfondos.testfondos.exception.ResourceNotFoundException;
import com.example.testfondos.testfondos.model.*;
import com.example.testfondos.testfondos.repository.*;
import software.amazon.awssdk.services.sns.SnsClient;
import software.amazon.awssdk.services.sns.model.PublishRequest;

import java.util.List;
import java.util.UUID;

public class InvestmentService {
    private final UserRepository userRepository;
    private final FundRepository fundRepository;
    private final TransactionRepository transactionRepository;
    private final SnsClient snsClient;
    private final String snsTopicArn;

    public InvestmentService(UserRepository userRepository, FundRepository fundRepository,
                             TransactionRepository transactionRepository,
                             SnsClient snsClient, String snsTopicArn) {
        this.userRepository = userRepository;
        this.fundRepository = fundRepository;
        this.transactionRepository = transactionRepository;
        this.snsClient = snsClient;
        this.snsTopicArn = snsTopicArn;
    }

    public Transaction subscribeToFund(String userId, String fundId) {
        // 1. Obtener datos
        User user = userRepository.getUser(userId);
        Fund fund = fundRepository.getFund(fundId);

        // 2. Validar Regla de Negocio: Saldo
        if (user.balance() < fund.minAmount()) {
            // Mensaje exacto requerido por el ejercicio
            throw new InsufficientFundsException(
                    "No tiene saldo disponible para vincularse al fondo " + fund.name()
            );
        }

        // 3. Actualizar Saldo
        long newBalance = user.balance() - fund.minAmount();
        userRepository.updateBalance(userId, newBalance);

        // 4. Crear Transacción
        Transaction tx = new Transaction(
                UUID.randomUUID().toString(),
                userId,
                fundId,
                "SUBSCRIBE",
                fund.minAmount(),
                System.currentTimeMillis()
        );
        transactionRepository.save(tx);

        // 5. Notificar
        sendNotification(user, "Suscripción exitosa al fondo: " + fund.name());

        return tx;
    }

    public Transaction cancelSubscription(String userId, String transactionId) {
        // 1. Buscar transacción original
        Transaction originalTx = transactionRepository.getTransaction(transactionId);

        if (!originalTx.userId().equals(userId) || !originalTx.type().equals("SUBSCRIBE")) {
            throw new ResourceNotFoundException("Transacción válida para cancelar");
        }

        // 2. Obtener fondo para saber cuánto retornar
        Fund fund = fundRepository.getFund(originalTx.fundId());

        // 3. Retornar saldo
        User user = userRepository.getUser(userId);
        userRepository.updateBalance(userId, user.balance() + fund.minAmount());

        // 4. Registrar cancelación
        Transaction cancelTx = new Transaction(
                UUID.randomUUID().toString(),
                userId,
                originalTx.fundId(),
                "CANCEL",
                fund.minAmount(),
                System.currentTimeMillis()
        );
        transactionRepository.save(cancelTx);

        sendNotification(user, "Cancelación exitosa. Saldo restaurado.");
        return cancelTx;
    }

    private void sendNotification(User user, String message) {
        // Implementación simplificada de envío SNS
        PublishRequest request = PublishRequest.builder()
                .topicArn(snsTopicArn)
                .message(message)
                .build();
        snsClient.publish(request);
    }

    /**
     * Obtiene el historial de transacciones de un usuario
     */
    public List<Transaction> getTransactionHistory(String userId) {
        // Validar que el usuario existe
        userRepository.getUser(userId); // Lanza ResourceNotFoundException si no existe

        // Obtener transacciones
        return transactionRepository.getTransactionsByUser(userId);
    }
}