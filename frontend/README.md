# Munchly frontend

React 18 single-page app built with Vite. The UI is responsive and uses the orange-and-cream Munchly design system.

## Run locally

```powershell
npm install
npm run dev        # http://localhost:5173
npm run build      # production files in dist/
```

The backend API Gateway is expected at port 8080. In development Vite forwards `/api/*` to the gateway (see `vite.config.js`).

## Pages

| Route | Page | Sign-in |
|---|---|---|
| `/` | Public homepage, cuisine categories, featured restaurants and app promotion | No |
| `/dashboard` | Customer dashboard and nearby restaurants | Yes |
| `/restaurants` | Restaurant directory with search, cuisine, veg and rating filters | No |
| `/restaurant/:id` | Restaurant details, full menu, cart and veg filter | No |
| `/profile` | Customer profile and saved addresses | Yes |
| `/checkout` | Address, payment method and bill | Yes |
| `/orders` | Order history | Yes |
| `/orders/:id` | Order tracking | Yes |
| `/login`, `/register` | Authentication | No |

## Docker

The multi-stage Dockerfile builds the React app with Node 22 (using `npm ci` when a lockfile is present, otherwise `npm install`) and serves the resulting static files with Nginx Alpine Slim. `nginx.conf` enables React Router fallback so refreshing `/dashboard`, `/restaurants` or `/restaurant/:id` returns the SPA entry point.

Build from this directory:

```powershell
docker build -t munchly-frontend:v2 .
docker run -d --name munchly-frontend -p 8080:80 munchly-frontend:v2
```

The `/api/*` requests still require the Munchly backend/API Gateway. Nginx serves the frontend only; backend source and APIs are not changed by this redesign.

## Notes

- Cart and authentication behavior are preserved through the existing contexts and API client.
- The offline cards shown when the backend is unavailable mirror the backend's sample seed catalogue and are explicitly marked as previews. Live API data takes precedence.
- Food category and hero artwork is bundled locally. Restaurant and dish photos continue to use their backend-provided image URLs when live data is available.
