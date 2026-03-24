package com.example.testfondos.testfondos.controller;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyRequestEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyResponseEvent;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.example.testfondos.testfondos.config.AwsConfig;
import com.example.testfondos.testfondos.exception.BusinessException;
import com.example.testfondos.testfondos.exception.ResourceNotFoundException;
import com.example.testfondos.testfondos.model.Transaction;
import com.example.testfondos.testfondos.service.InvestmentService;

import java.util.List;
import java.util.Map;

/**
 * Handler para consultar el historial de transacciones del usuario.
 * Endpoint: GET /transactions/history
 */
public class HistoryHandler implements RequestHandler<APIGatewayProxyRequestEvent, APIGatewayProxyResponseEvent> {

    private static final ObjectMapper mapper = new ObjectMapper();
    private static final InvestmentService service = AwsConfig.getInvestmentService();

    @Override
    public APIGatewayProxyResponseEvent handleRequest(APIGatewayProxyRequestEvent input, Context context) {
        Map<String, String> headers = Map.of(
                "Content-Type", "application/json",
                "Access-Control-Allow-Origin", "*"
        );

        try {
            // 1. Extraer Usuario del JWT (Cognito)
            String userId = extractUserIdFromContext(input);

            if (userId == null || userId.isEmpty()) {
                context.getLogger().log("Error: No se pudo identificar al usuario");
                return new APIGatewayProxyResponseEvent()
                        .withStatusCode(401)
                        .withHeaders(headers)
                        .withBody("{\"error\": \"No autorizado. Usuario no identificado.\"}");
            }

            // 2. Ejecutar Lógica de negocio - Obtener historial
            List<Transaction> transactions = service.getTransactionHistory(userId);

            // 3. Responder Éxito
            String body = mapper.writeValueAsString(transactions);
            return new APIGatewayProxyResponseEvent()
                    .withStatusCode(200)
                    .withHeaders(headers)
                    .withBody(body);

        } catch (ResourceNotFoundException e) {
            return new APIGatewayProxyResponseEvent()
                    .withStatusCode(404)
                    .withHeaders(headers)
                    .withBody("{\"error\": \"" + escapeJson(e.getMessage()) + "\"}");

        } catch (JsonProcessingException e) {
            context.getLogger().log("Error de procesamiento JSON: " + e.getMessage());
            return new APIGatewayProxyResponseEvent()
                    .withStatusCode(500)
                    .withHeaders(headers)
                    .withBody("{\"error\": \"Error al serializar la respuesta\"}");

        } catch (BusinessException e) {
            return new APIGatewayProxyResponseEvent()
                    .withStatusCode(400)
                    .withHeaders(headers)
                    .withBody("{\"error\": \"" + escapeJson(e.getMessage()) + "\"}");

        } catch (Exception e) {
            context.getLogger().log("Error interno no controlado: " + e.getMessage());
            e.printStackTrace();
            return new APIGatewayProxyResponseEvent()
                    .withStatusCode(500)
                    .withHeaders(headers)
                    .withBody("{\"error\": \"Error interno del servidor\"}");
        }
    }

    /**
     * Método auxiliar para extraer el userId de forma segura desde el contexto de API Gateway
     */
    private String extractUserIdFromContext(APIGatewayProxyRequestEvent input) {
        try {
            var authorizer = input.getRequestContext().getAuthorizer();
            if (authorizer == null) {
                return null;
            }

            @SuppressWarnings("unchecked")
            Map<String, Object> authorizerMap = (Map<String, Object>) authorizer;

            Object claimsObj = authorizerMap.get("claims");
            if (claimsObj instanceof Map<?, ?> claimsMap) {
                Object sub = claimsMap.get("sub");
                if (sub != null) {
                    return sub.toString();
                }
            }

            Object principalId = authorizerMap.get("principalId");
            return principalId != null ? principalId.toString() : null;

        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Método auxiliar para escapar caracteres especiales en mensajes de error JSON
     */
    private String escapeJson(String message) {
        if (message == null) return "";
        return message.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }
}