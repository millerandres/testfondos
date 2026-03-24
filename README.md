# Investment Platform API

## ⚠️ Disclaimer

**Este repositorio no corresponde a código oficial de testfondos, únicamente corresponde a una prueba técnica personal.**

Los nombres de recursos, tablas y servicios utilizados son genéricos y no tienen relación con infraestructura real de ninguna entidad financiera.

## Descripción

Plataforma serverless para gestión de fondos de inversión que permite:
- Suscribirse a nuevos fondos
- Cancelar suscripciones
- Consultar historial de transacciones
- Recibir notificaciones por Email/SMS

## Arquitectura

Client │────▶│ API Gateway │────▶│ Lambda │
│ (Postman) │ │ (REST) │ │ (Java 21) │

DynamoDB │ │ DynamoDB │ │ DynamoDB │
│ (Users) │ │ (Funds) │ │(Transactions) │
└───────────────┘ └─────────

SNS │
│ (Email/SMS) │

## Tecnologías

- **Lenguaje:** Java 21
- **Framework:** Serverless Framework
- **Cloud:** AWS (Lambda, API Gateway, DynamoDB, SNS, Cognito)
- **Build:** Maven
- **Testing:** JUnit 5, Mockito

## Endpoints

| Método | Endpoint | Descripción |
|--------|----------|-------------|
| POST | `/funds/subscribe` | Suscribirse a un fondo |
| POST | `/funds/cancel` | Cancelar suscripción |
| GET | `/transactions/history` | Ver historial |

## Prerrequisitos

- Java 21
- Maven 3.8+
- Node.js 18+
- Serverless Framework (`npm install -g serverless`)
- AWS CLI configurado (`aws configure`)
- Cuenta AWS (Free Tier)

## Instalación y Despliegue

### 1. Clonar repositorio
```bash
git clone <repository-url>
cd investment-platform-api


Compilar proyecto
mvn clean package

Desplegar en AWS
# Desarrollo
serverless deploy --stage dev

# Producción
serverless deploy --stage prod

Obtener URLs de los endpoints
serverless info

Inicializar Datos (Fondos)
# Opción 1: Usar AWS CLI
aws dynamodb put-item --table-name investment-platform-api-funds-dev --item '{
  "fundId": {"S": "1"},
  "name": {"S": "FPV_RECAUDADORA"},
  "minAmount": {"N": "75000"},
  "category": {"S": "FPV"}
}'

# Opción 2: Ejecutar clase Java de inicialización
mvn exec:java -Dexec.mainClass="com.example.testfondos.testfondos.util.FundsSeeder"

Pruebas con Postman
Importar colección desde /docs/postman-collection.json
Configurar variable baseUrl con la URL de API Gateway
Configurar token de autorización (Cognito)
Ejecutar requests

Variables de Entorno
Variable
Descripción
USERS_TABLE
Nombre de tabla de usuarios
FUNDS_TABLE
Nombre de tabla de fondos
TRANSACTIONS_TABLE
Nombre de tabla de transacciones
SNS_TOPIC_ARN
ARN del topic SNS
AWS_REGION
Región de AWS

Monitoreo
Logs en Amazon CloudWatch
Métricas en Amazon CloudWatch Dashboard
Alertas configurables vía Amazon SNS
Costos Estimados (Free Tier)
Lambda: 1M requests/mes gratis
API Gateway: 1M requests/mes gratis
DynamoDB: 25 GB storage gratis
SNS: 1M publicaciones/mes gratis

despliegue
## 🚀 Comandos para Desplegar

### Paso 1: Instalar Serverless Framework
```bash
npm install -g serverless

Configurar AWS CLI
aws configure
# Ingresa:
# - AWS Access Key ID
# - AWS Secret Access Key
# - Default region name: us-east-1
# - Default output format: json

Compilar el proyecto
mvn clean package

desplegar
serverless deploy --stage dev

Ver outputs
serverless info