# Krikbuzz Live

Krikbuzz Live is a React/Vite client and Spring Boot API. It needs Ubuntu (or a compatible Linux environment), JDK 21, Maven, Node 22, PostgreSQL, and Redis. Docker is not required.

## Run locally

From the project directory, install and start PostgreSQL and Redis once:

```bash
bash setup.sh
```

Run the backend in one terminal. The database defaults to `krik:krik` on `localhost:5432`, matching `setup.sh`.

```bash
cd backend
ADMIN_EMAIL=admin@example.com ADMIN_PASSWORD='change-this-password' mvn spring-boot:run
```

Set `GEMINI_API_KEY` in the same command or in your shell if you want Gemini commentary, moderation, and natural-language question classification. The app also starts without it and uses its deterministic answer/commentary fallbacks. If PostgreSQL reports another port, set `DB_URL=jdbc:postgresql://localhost:PORT/krikbuzz`.

Run the frontend in a second terminal:

```bash
cd frontend
npm install
npm run dev
```

Open <http://localhost:5173>. Vite proxies `/api` and `/ws` to `http://localhost:8080` by default, so keep the backend running. To point the frontend at another backend, set `API_URL` before starting Vite.

## Contract and live behavior

- `GET /api/health` returns `{ "status": "ok" }`.
- Signup creates a `fan`; only the configured admin account is created with the `admin` role. Passwords are BCrypt hashed and API sessions use expiring bearer tokens.
- `GET /api/matches/{id}/balls?since=N` returns balls ordered by their increasing match sequence. `/ws?matchId={id}&since=N` replays later balls before sending live balls.
- Predictions accept only `0-5`, `6-10`, and `11+`; a unique database constraint protects one prediction per user and over, including concurrent requests across instances.
- Chat has a Redis-backed five messages per ten seconds limit and broadcasts accepted messages over `/ws`.
- Commentary, chat moderation, and match summaries run outside the delivery path. Ask answers are calculated from stored ball data after the model selects a supported question type.

Use `Authorization: Bearer <token>` for predictions, chat posts, and the admin-only simulator endpoint.

## Deploy the frontend on Vercel

Deploy the Vite app from this repository with Vercel's project root set to `krikbuzz-live/frontend`, build command `npm run build`, and output directory `dist`. Add `VITE_API_URL` as the public HTTPS origin of the deployed backend, with no trailing slash, then redeploy. The browser uses that URL for both `/api` requests and the `/ws` WebSocket.

The Spring Boot backend needs a continuously running Java service for its scheduled simulator. Deploy it to a persistent Java/container host and provision PostgreSQL and Redis there. Configure these backend environment variables:

```text
DB_URL=jdbc:postgresql://<host>:<port>/<database>
DB_USER=<database-user>
DB_PASSWORD=<database-password>
REDIS_URL=rediss://default:<redis-password>@<redis-host>:<redis-port>
FRONTEND_ORIGINS=https://<your-vercel-domain>,https://*.vercel.app
ADMIN_EMAIL=<admin-email>
ADMIN_PASSWORD=<long-random-password>
GEMINI_API_KEY=<optional-gemini-key>
```

Use the exact production Vercel origin in `FRONTEND_ORIGINS`; the wildcard is optional and permits Vercel preview deployments. Keep database, Redis, admin, and Gemini credentials on the backend only. Vercel's Java-capable Container runtime is currently beta; because this app runs a scheduled simulator, use a persistent backend service unless you have verified your selected Vercel container configuration stays available for that workload.

## Two backend instances

Run the second backend with `SERVER_PORT=8081 SIMULATOR_ENABLED=false`; both instances must use the same PostgreSQL and Redis. Redis pub/sub fans out balls and chat to connected clients on both instances. The simulator runs only on the first instance and has no automatic failover.

## Temporary Render demo

The repository-root `render.yaml` defines the Spring Boot API, PostgreSQL, and Redis-compatible Key Value services in Singapore. In Render, create a Blueprint from this GitHub repository and provide `ADMIN_EMAIL`, `ADMIN_PASSWORD`, and `GEMINI_API_KEY` when prompted (`GEMINI_API_KEY` can be left empty). After the API deploys, set the frontend's `VITE_API_URL` to the API's public `onrender.com` origin and redeploy the frontend.

This Blueprint uses Render's free plans for a temporary demo. Free web services can sleep when idle, the free database expires after 30 days, and free Key Value does not persist data across restarts. Upgrade these services before relying on continuous live simulation or keeping user data.
