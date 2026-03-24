package com.example.testfondos.testfondos.controller;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyRequestEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyResponseEvent;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.example.testfondos.testfondos.config.AwsConfig;
import com.example.testfondos.testfondos.exception.BusinessException;
import com.example.testfondos.testfondos.exception.InsufficientFundsException;
import com.example.testfondos.testfondos.exception.ResourceNotFoundException;
import com.example.testfondos.testfondos.service.InvestmentService;

import java.util.Map;

/**
 * Handler para la operación de suscripción a un fondo de inversión.
 * Endpoint: POST /funds/subscribe
 */
public class SubscribeHandler implements RequestHandler<APIGatewayProxyRequestEvent, APIGatewayProxyResponseEvent> {

    private static final ObjectMapper mapper = new ObjectMapper();

    // Inicializar servicios una sola vez (contenedor Lambda reutilizable)
    private static final InvestmentService service = AwsConfig.getInvestmentService();

    @Override
    public APIGatewayProxyResponseEvent handleRequest(APIGatewayProxyRequestEvent input, Context context) {
        Map<String, String> headers = Map.of(
                "Content-Type", "application/json",
                "Access-Control-Allow-Origin", "*" // CORS para pruebas
        );

        try {
            // 1. Extraer Usuario del JWT (Cognito) - Forma segura con validación de nulls
            String userId = extractUserIdFromContext(input);

            if (userId == null || userId.isEmpty()) {
                context.getLogger().log("Error: No se pudo identificar al usuario");
                return new APIGatewayProxyResponseEvent()
                        .withStatusCode(401)
                        .withHeaders(headers)
                        .withBody("{\"error\": \"No autorizado. Usuario no identificado.\"}");
            }

            // 2. Validar que el body no sea null
            if (input.getBody() == null || input.getBody().isEmpty()) {
                return new APIGatewayProxyResponseEvent()
                        .withStatusCode(400)
                        .withHeaders(headers)
                        .withBody("{\"error\": \"Body de la solicitud vacío o inválido\"}");
            }

            // 3. Parsear Body
            SubscribeRequest request = mapper.readValue(input.getBody(), SubscribeRequest.class);

            if (request.getFundId() == null || request.getFundId().isEmpty()) {
                return new APIGatewayProxyResponseEvent()
                        .withStatusCode(400)
                        .withHeaders(headers)
                        .withBody("{\"error\": \"El campo fundId es obligatorio\"}");
            }

            // 4. Ejecutar Lógica de negocio
            var transaction = service.subscribeToFund(userId, request.getFundId());

            // 5. Responder Éxito
            String body = mapper.writeValueAsString(transaction);
            return new APIGatewayProxyResponseEvent()
                    .withStatusCode(200)
                    .withHeaders(headers)
                    .withBody(body);

        } catch (InsufficientFundsException e) {
            // Manejo específico para regla de negocio: saldo insuficiente
            return new APIGatewayProxyResponseEvent()
                    .withStatusCode(400)
                    .withHeaders(headers)
                    .withBody("{\"error\": \"" + escapeJson(e.getMessage()) + "\"}");

        } catch (ResourceNotFoundException e) {
            return new APIGatewayProxyResponseEvent()
                    .withStatusCode(404)
                    .withHeaders(headers)
                    .withBody("{\"error\": \"" + escapeJson(e.getMessage()) + "\"}");

        } catch (JsonProcessingException e) {
            context.getLogger().log("Error de procesamiento JSON: " + e.getMessage());
            return new APIGatewayProxyResponseEvent()
                    .withStatusCode(400)
                    .withHeaders(headers)
                    .withBody("{\"error\": \"Formato de solicitud inválido\"}");

        } catch (BusinessException e) {
            // Catch genérico para otras excepciones de negocio
            return new APIGatewayProxyResponseEvent()
                    .withStatusCode(400)
                    .withHeaders(headers)
                    .withBody("{\"error\": \"" + escapeJson(e.getMessage()) + "\"}");

        } catch (Exception e) {
            context.getLogger().log("Error interno no controlado: " + e.getMessage());
            e.printStackTrace(); // Para CloudWatch logs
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
            // 1. Primero intentar con header para desarrollo local
            String userIdFromHeader = input.getHeaders().get("X-User-Id");
            if (userIdFromHeader != null && !userIdFromHeader.isEmpty()) {
                return userIdFromHeader;
            }

            // 2. Intentar con authorizer (producción con Cognito)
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
            if (principalId != null) {
                return principalId.toString();
            }

        } catch (ClassCastException | NullPointerException e) {
            // Loggear pero no fallar
        }
        return null;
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

    /**
     * Clase interna para mapear el request JSON de suscripción
     * Jackson requiere getters/setters públicos o campos públicos
     */
    public static class SubscribeRequest {
        private String fundId;

        public SubscribeRequest() {
            // Constructor vacío requerido por Jackson
        }

        public String getFundId() {
            return fundId;
        }

        public void setFundId(String fundId) {
            this.fundId = fundId;
        }
    }
}