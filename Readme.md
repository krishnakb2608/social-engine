# Social Engine — Spring Boot Microservice

## Tech Stack
Java 17, Spring Boot 3.x, PostgreSQL, Redis, Docker

## Setup Instructions
1. Clone the repo
2. Run: `docker compose up -d`
3. Run the app from IntelliJ or `./mvnw spring-boot:run`
4. Import `social-engine.postman_collection.json` into Postman

## API Endpoints
| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | /api/users | Create a user |
| POST | /api/bots | Create a bot |
| POST | /api/posts | Create a post |
| POST | /api/posts/{id}/comments | Add a comment |
| POST | /api/posts/{id}/like | Like a post |
| GET  | /api/posts/{id}/virality | Get virality score |

## Thread Safety — How Atomic Locks Work

### Horizontal Cap (100 bot replies per post)
Redis INCR is a single atomic operation processed by Redis
single-threaded core. Even under 200 concurrent requests,
each INCR is processed one at a time. The counter goes
1, 2, 3... exactly. When a thread gets back 101, it knows
it is the 101st — it decrements to compensate and rejects
with 429. Threads 1-100 always pass. Exactly 100 bot
comments are saved. Guaranteed.

### Cooldown Cap (10-minute bot cooldown)
Redis SET NX (setIfAbsent) is an atomic compare-and-set.
Only ONE thread can set a key from non-existent to a value.
All others get FALSE and are rejected immediately. The key
auto-expires after 10 minutes via Redis TTL.

### Statelessness
All counters, cooldowns, and notification queues live
exclusively in Redis. Zero Java HashMap or static variables.
The Spring Boot app is completely stateless.