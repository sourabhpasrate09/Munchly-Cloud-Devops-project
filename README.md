# Munchly

A food delivery platform in the style of Swiggy and Zomato, built as a microservices project.
Browse restaurants, build a cart, check out with an address and payment method, and watch your rider on a live tracker.

- **Frontend:** React 18 + Vite
- **Backend:** Java 17, Spring Boot 3.3, Spring Cloud Gateway, six independent services
- **Data:** PostgreSQL (users, orders, payments) and MongoDB (restaurants, delivery)

## Architecture

```
                         React app (Vite, :5173)
                                  |   /api/*
                                  v
                        +--------------------+
                        |    api-gateway     |  :8080  validates the JWT,
                        +--------------------+         forwards X-User-Id
            +------------+---------+----------+
            v                      v          v
     user-service         restaurant-service  order-service  :8083
        :8081                   :8082          |      |
     PostgreSQL userdb     MongoDB restaurantdb|      |
                                               v      v
                                   payment-service   delivery-service
                                       :8084             :8085
                                  PostgreSQL paymentdb  MongoDB deliverydb
```

| Service | Port | What it does |
|---|---|---|
| api-gateway | 8080 | Single entry point, JWT check, routing |
| user-service | 8081 | Register, login (JWT), profile, saved addresses |
| restaurant-service | 8082 | Restaurants, menus, search and filters, sample data |
| order-service | 8083 | Prices the cart, places orders, order history, tracking |
| payment-service | 8084 | Mock payments (UPI, card, cash on delivery) |
| delivery-service | 8085 | Assigns riders and simulates delivery progress |

**Placing an order:** the frontend calls `POST /api/orders`. order-service re-prices the cart from restaurant-service,
saves the order, asks payment-service to charge it, then asks delivery-service to assign a rider.

## Repository layout

```
munchly/
├── README.md
├── docs/API.md            every endpoint, with request and response examples
├── backend/               six Spring Boot services (see backend/README.md)
└── frontend/              React app (see frontend/README.md)
```

## Run it locally

You need **Java 17**, **Maven 3.9+**, **Node 18+**, **PostgreSQL 14+** and **MongoDB 6+** running on their default ports.

1. **Create the PostgreSQL databases (once):**
   ```
   psql -U postgres -f backend/db/init-postgres.sql
   ```
   MongoDB creates its databases automatically.

2. **Start the backend.** Open one terminal per service, in this order, and run in each:
   ```
   cd backend/restaurant-service && mvn spring-boot:run
   cd backend/payment-service    && mvn spring-boot:run
   cd backend/delivery-service   && mvn spring-boot:run
   cd backend/user-service       && mvn spring-boot:run
   cd backend/order-service      && mvn spring-boot:run
   cd backend/api-gateway        && mvn spring-boot:run
   ```
   Sample restaurants and riders are created on first start.

3. **Start the frontend:**
   ```
   cd frontend
   npm install
   npm run dev
   ```
   Open http://localhost:5173

## Demo walkthrough

1. Browse restaurants, search for "biryani", filter by cuisine.
2. Open a restaurant, add dishes, then go to checkout (you will be asked to create an account).
3. Add an address, pick a payment method and place the order.
4. Watch the tracker: confirmed, preparing, on the way, delivered. A demo order finishes in about a minute.
5. To see a failed payment, order more than ₹5,000 worth of food.

## Documentation

- [API reference](docs/API.md)
- [Backend guide](backend/README.md)
- [Frontend guide](frontend/README.md)

## Next steps

Dockerfiles and a docker-compose file, then the CI/CD pipeline and infrastructure.
