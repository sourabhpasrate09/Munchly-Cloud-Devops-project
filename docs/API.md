# Munchly API reference

Everything the frontend calls goes through the **API gateway**: `http://localhost:8080`.
The other services are internal; their ports are listed so you can call them directly while developing.

| Service | Port | Gateway prefix | Database |
|---|---|---|---|
| api-gateway | 8080 | (entry point) | none |
| user-service | 8081 | `/api/auth`, `/api/users` | PostgreSQL `userdb` |
| restaurant-service | 8082 | `/api/restaurants` | MongoDB `restaurantdb` |
| order-service | 8083 | `/api/orders` | PostgreSQL `orderdb` |
| payment-service | 8084 | not exposed (internal) | PostgreSQL `paymentdb` |
| delivery-service | 8085 | not exposed (internal) | MongoDB `deliverydb` |

## Conventions

- JSON in, JSON out. Money is in rupees (`249.0`).
- **Auth:** send `Authorization: Bearer <token>` (the token comes from register or login).
  - *Public:* `/api/auth/*` and every `GET /api/restaurants...`
  - *Everything else needs a token.* The gateway validates it and passes the user id to services as `X-User-Id`.
- **Errors** use the standard Spring shape:

```json
{ "timestamp": "2026-11-10T10:15:30.120+00:00", "status": 409, "error": "Conflict",
  "message": "An account with this email already exists", "path": "/api/auth/register" }
```

| Status | Meaning |
|---|---|
| 400 | Invalid input |
| 401 | Missing, invalid or expired token, or wrong login |
| 402 | Payment failed (order saved as `PAYMENT_FAILED`) |
| 404 | Not found (or not yours) |
| 409 | Conflict (email already registered) |
| 503 | A downstream service is unavailable |

---

## Auth (user-service)

### POST `/api/auth/register`  (public)
```json
{ "name": "Asha Rao", "email": "asha@example.com", "password": "secret123", "phone": "9000000000" }
```
`201` response (same shape for login):
```json
{ "token": "eyJhbGciOi...", "user": { "id": 1, "name": "Asha Rao", "email": "asha@example.com", "phone": "9000000000" } }
```
Rules: name, email and password required; password 6 to 72 characters; email unique.

### POST `/api/auth/login`  (public)
```json
{ "email": "asha@example.com", "password": "secret123" }
```
`200` with the same response as register. `401` if the email or password is wrong.

### GET `/api/users/me`
Returns the signed-in user: `{ "id": 1, "name": "...", "email": "...", "phone": "..." }`

### GET `/api/users/me/addresses`
```json
[ { "id": 3, "userId": 1, "label": "Home", "line1": "12 Palm Residency", "area": "Riverside", "city": "Pune", "pincode": "411001" } ]
```

### POST `/api/users/me/addresses`
```json
{ "label": "Home", "line1": "12 Palm Residency", "area": "Riverside", "city": "Pune", "pincode": "411001" }
```
`201` returns the saved address. All fields required.

### DELETE `/api/users/me/addresses/{id}`
`204` on success. `404` if the address is not yours.

---

## Restaurants (restaurant-service)

### GET `/api/restaurants`  (public)
Query parameters (all optional):

| Param | Example | Meaning |
|---|---|---|
| `q` | `biryani` | Matches restaurant name, cuisine or any dish name |
| `cuisine` | `Pizza` | Exact cuisine |
| `veg` | `true` | Pure-veg restaurants only |
| `minRating` | `4` | Minimum rating |
| `sort` | `rating`, `time`, `cost` | Default `rating` (highest first) |

```json
[ { "id": "6720f1...", "name": "Spice Route Kitchen", "cuisines": ["North Indian", "Biryani"],
    "rating": 4.4, "deliveryMins": 32, "costForTwo": 600, "area": "Central Market",
    "offer": "20% OFF up to ₹100", "pureVeg": false, "emoji": "🍛", "accent": "#C2410C", "imageUrl": null } ]
```

### GET `/api/restaurants/cuisines`  (public)
`["Asian", "Biryani", "Burgers", ...]`

### GET `/api/restaurants/{id}`  (public)
Same fields as the list, plus the full menu:
```json
{ "id": "6720f1...", "name": "Spice Route Kitchen", "...": "...",
  "menu": [ { "id": "butter-chicken", "name": "Butter Chicken", "description": "Slow-cooked in a tomato and cream gravy",
              "price": 329.0, "veg": false, "category": "Mains", "bestseller": true, "emoji": "🍛" } ] }
```

---

## Orders (order-service)

### POST `/api/orders`
```json
{ "restaurantId": "6720f1...",
  "items": [ { "itemId": "butter-chicken", "quantity": 2 }, { "itemId": "garlic-naan", "quantity": 3 } ],
  "deliveryAddress": "Home: 12 Palm Residency, Riverside, Pune 411001",
  "paymentMethod": "UPI" }
```
`paymentMethod` is `UPI`, `CARD` or `COD`. Quantity is 1 to 20.

**Prices are never taken from the request.** The server reads them from the restaurant's menu and calculates the bill:
delivery fee is ₹40 below ₹400 (free from ₹400), tax is 5% of the item total.

What happens inside: price the cart, save the order, call payment-service, then call delivery-service to assign a rider.

`201` response:
```json
{ "id": 12, "userId": 1, "restaurantId": "6720f1...", "restaurantName": "Spice Route Kitchen",
  "restaurantEmoji": "🍛", "restaurantAccent": "#C2410C",
  "items": [ { "itemId": "butter-chicken", "name": "Butter Chicken", "price": 329.0, "quantity": 2 } ],
  "subtotal": 853.0, "deliveryFee": 0.0, "taxes": 42.65, "total": 895.65,
  "deliveryAddress": "Home: 12 Palm Residency, Riverside, Pune 411001",
  "paymentMethod": "UPI", "paymentStatus": "SUCCESS", "paymentRef": "TXN8F2A91C0DE",
  "status": "CONFIRMED", "createdAt": "2026-11-10T10:15:30.120" }
```
`402` with a message if payment fails.

Order `status` values: `PENDING`, `PAYMENT_FAILED`, `CONFIRMED`, `PREPARING`, `OUT_FOR_DELIVERY`, `DELIVERED`.

### GET `/api/orders`
Your orders, newest first (same shape as above).

### GET `/api/orders/{id}`
One of your orders. `404` if it is not yours.

### GET `/api/orders/{id}/tracking`
Live delivery status (the frontend polls this every 3 seconds):
```json
{ "orderId": 12, "restaurantName": "Spice Route Kitchen", "address": "Home: 12 Palm Residency, ...",
  "partnerName": "Sneha Patil", "partnerVehicle": "Scooter", "partnerRating": 4.9,
  "status": "OUT_FOR_DELIVERY", "stageIndex": 2, "routeProgress": 0.45, "etaMinutes": 11 }
```
Stages are simulated from elapsed time: one stage every 20 seconds (`STEP_SECONDS`), so a demo order is delivered after about a minute.
`routeProgress` is 0 to 1 and tells the UI how far the rider is along the road.

---

## Internal APIs (not exposed by the gateway)

### payment-service (`:8084`)
**POST `/api/payments`**
```json
{ "orderId": 12, "userId": 1, "amount": 895.65, "method": "UPI" }
```
Returns `201` with the payment record:
```json
{ "id": 7, "orderId": 12, "userId": 1, "amount": 895.65, "method": "UPI", "status": "SUCCESS",
  "transactionRef": "TXN8F2A91C0DE", "failureReason": null, "createdAt": "2026-11-10T10:15:30.300" }
```
`status` is `SUCCESS`, `PENDING_COLLECTION` (cash on delivery) or `FAILED`.
The mock gateway declines any amount above `PAYMENT_MAX_AMOUNT` (default ₹5,000), which is an easy way to test the failure flow.

**GET `/api/payments/order/{orderId}`**: payment attempts for an order.

### delivery-service (`:8085`)
**POST `/api/deliveries`**
```json
{ "orderId": 12, "restaurantName": "Spice Route Kitchen", "address": "Home: 12 Palm Residency, ..." }
```
Assigns a random rider (idempotent per order) and returns the tracking view.

**GET `/api/deliveries/order/{orderId}`**: tracking view (same JSON as `/api/orders/{id}/tracking`).

### Health checks (every service)
`GET /actuator/health`, plus `/actuator/health/liveness` and `/actuator/health/readiness`.

---

## Try it with curl

```bash
# 1. register and capture the token
TOKEN=$(curl -s localhost:8080/api/auth/register -H 'Content-Type: application/json' \
  -d '{"name":"Asha Rao","email":"asha@example.com","password":"secret123"}' | sed -E 's/.*"token":"([^"]+)".*/\1/')

# 2. browse (public)
curl -s "localhost:8080/api/restaurants?q=pizza"

# 3. pick a restaurant id from step 2, then place an order
curl -s localhost:8080/api/orders -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"restaurantId":"<ID>","items":[{"itemId":"margherita","quantity":2}],"deliveryAddress":"Home: test address","paymentMethod":"UPI"}'

# 4. track it
curl -s localhost:8080/api/orders/1/tracking -H "Authorization: Bearer $TOKEN"
```
