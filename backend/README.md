# Munchly backend

Six Spring Boot 3.3 services on Java 17. Each one is an independent Maven project with its own `pom.xml`,
so it can be built, tested and containerised on its own.

```
backend/
├── api-gateway/          :8080  Spring Cloud Gateway + JWT filter
├── user-service/         :8081  JPA, PostgreSQL userdb
├── restaurant-service/   :8082  Spring Data MongoDB, restaurantdb
├── order-service/        :8083  JPA, PostgreSQL orderdb
├── payment-service/      :8084  JPA, PostgreSQL paymentdb
├── delivery-service/     :8085  Spring Data MongoDB, deliverydb
└── db/init-postgres.sql  creates the three PostgreSQL databases
```

## Build and test

```
cd <service>
mvn clean package          # builds target/<service>-1.0.0.jar and runs unit tests
mvn spring-boot:run        # run without packaging
```

Unit tests: `order-service` (billing rules). Add more as you extend the services.

## Configuration

Every setting has a local default and can be overridden with an environment variable.

| Service | Variable | Default |
|---|---|---|
| user-service | `DB_URL`, `DB_USER`, `DB_PASSWORD` | `jdbc:postgresql://localhost:5432/userdb`, `munchly`, `munchly123` |
| user-service, api-gateway | `JWT_SECRET` | dev secret (**must be identical in both, and changed in production**) |
| order-service | `DB_URL`, `DB_USER`, `DB_PASSWORD` | `.../orderdb` |
| order-service | `RESTAURANT_SERVICE_URL` | `http://localhost:8082` |
| order-service | `PAYMENT_SERVICE_URL` | `http://localhost:8084` |
| order-service | `DELIVERY_SERVICE_URL` | `http://localhost:8085` |
| payment-service | `DB_URL`, `DB_USER`, `DB_PASSWORD` | `.../paymentdb` |
| payment-service | `PAYMENT_MAX_AMOUNT` | `5000` (mock gateway declines above this) |
| restaurant-service | `MONGO_URI` | `mongodb://localhost:27017/restaurantdb` |
| delivery-service | `MONGO_URI` | `mongodb://localhost:27017/deliverydb` |
| delivery-service | `STEP_SECONDS` | `20` (seconds per delivery stage) |
| api-gateway | `USER_SERVICE_URL`, `RESTAURANT_SERVICE_URL`, `ORDER_SERVICE_URL` | `http://localhost:8081`, `:8082`, `:8083` |

Health endpoints (all services): `/actuator/health`, `/actuator/health/liveness`, `/actuator/health/readiness`.

## Design notes

- **Database per service.** No service reads another service's database; they talk over HTTP.
- **Why two databases.** PostgreSQL for money and orders (transactions, relations). MongoDB for restaurant menus
  (one document holds a whole menu) and delivery records.
- **JWT at the edge.** user-service issues the token. The gateway validates it, strips any incoming `X-User-Id`
  header, and sets the real one. Downstream services trust that header, so they must **never be reachable
  from outside except through the gateway**.
- **Server-side pricing.** order-service ignores prices from the browser and uses restaurant-service's menu.
- **Internal services.** payment-service and delivery-service have no gateway route. Tracking goes through
  `GET /api/orders/{id}/tracking`, which checks the order belongs to the caller first.
- **Simulated delivery.** The rider's stage is calculated from time since the order was created, so there is no scheduler.

## Known limitations (good topics to improve later)

- `ddl-auto: update` creates tables automatically. A real project would use Flyway migrations.
- Placing an order is a simple sequence of calls, not a saga. If delivery assignment fails, the order stays confirmed with no rider.
- No retries or circuit breakers between services yet.
- Restaurant search filters in memory, which is fine for a small catalog.
- Secrets use dev defaults. Use a secret manager in real deployments.
