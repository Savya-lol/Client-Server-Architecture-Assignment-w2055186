# Smart Campus Sensor & Room Management API

This project implements the 5COSC022W Client-Server Architectures coursework brief as a JAX-RS API built with Jersey and an embedded Grizzly HTTP server. The service manages rooms, sensors, and nested sensor readings entirely in memory using Java collections, as required by the specification.

## API overview

- Base URL: `http://localhost:8080/api/v1`
- Persistence: in-memory only, no database
- Media type: `application/json`
- Main resources:
  - `GET /api/v1` discovery metadata
  - `GET|POST /api/v1/rooms`
  - `GET|DELETE /api/v1/rooms/{roomId}`
  - `GET|POST /api/v1/sensors`
  - `GET /api/v1/sensors/{sensorId}`
  - `GET|POST /api/v1/sensors/{sensorId}/readings`
  - `GET /api/v1/sensors/{sensorId}/readings/{readingId}`

## Design summary

- `SmartCampusApplication` is the JAX-RS application entry point and declares `@ApplicationPath("/api/v1")`.
- `SmartCampusStore` is a shared in-memory store backed by `ConcurrentHashMap` plus synchronized mutation methods for multi-entity updates.
- `RoomResource`, `SensorResource`, and `SensorReadingResource` implement the REST API.
- `SensorResource` delegates `/sensors/{sensorId}/readings` to a dedicated sub-resource class to keep nested history logic separate.
- Custom exception mappers convert business and framework failures into JSON error payloads.
- `ApiLoggingFilter` logs request method/URI and final response status for every call.

## Build and run

### Prerequisites

- JDK 8 or newer
- Internet access on the first wrapper run so Maven Wrapper can download Maven

### Windows

```powershell
.\mvnw.cmd clean package
java -jar target\smart-campus-api-1.0.0.jar
```

### macOS / Linux

```bash
chmod +x mvnw
./mvnw clean package
java -jar target/smart-campus-api-1.0.0.jar
```

When the server starts, the API is available at [http://localhost:8080/api/v1](http://localhost:8080/api/v1).

## Sample curl commands

```bash
curl http://localhost:8080/api/v1
```

```bash
curl -X POST http://localhost:8080/api/v1/rooms \
  -H "Content-Type: application/json" \
  -d '{"id":"LIB-301","name":"Library Quiet Study","capacity":120}'
```

```bash
curl http://localhost:8080/api/v1/rooms/LIB-301
```

```bash
curl -X POST http://localhost:8080/api/v1/sensors \
  -H "Content-Type: application/json" \
  -d '{"id":"CO2-001","type":"CO2","status":"ACTIVE","currentValue":500.0,"roomId":"LIB-301"}'
```

```bash
curl "http://localhost:8080/api/v1/sensors?type=CO2"
```

```bash
curl -X POST http://localhost:8080/api/v1/sensors/CO2-001/readings \
  -H "Content-Type: application/json" \
  -d '{"id":"reading-1","timestamp":1714646400000,"value":612.4}'
```

```bash
curl -X DELETE http://localhost:8080/api/v1/rooms/LIB-301
```

```bash
curl -X POST http://localhost:8080/api/v1/sensors \
  -H "Content-Type: application/json" \
  -d '{"id":"TEMP-002","type":"Temperature","status":"MAINTENANCE","currentValue":0.0,"roomId":"LIB-301"}'
```

```bash
curl -X POST http://localhost:8080/api/v1/sensors/TEMP-002/readings \
  -H "Content-Type: application/json" \
  -d '{"value":20.0}'
```

## Expected error examples

- Deleting a room that still has sensors returns `409 Conflict`
- Creating a sensor with an unknown `roomId` returns `422 Unprocessable Entity`
- Posting a reading to a `MAINTENANCE` sensor returns `403 Forbidden`
- Sending a non-JSON payload to a JSON endpoint returns `415 Unsupported Media Type`
- Sending malformed JSON returns `400 Bad Request`

## Conceptual report answers

The same report answers are also available in [REPORT.md](REPORT.md) for easy export to PDF.

### Part 1

#### 1.1 Resource lifecycle and in-memory synchronization

By default, JAX-RS resources are request-scoped: the runtime usually creates a new resource instance for each incoming request. That default is useful because resource classes can stay mostly stateless, while shared state is pushed into application services. In this project, the shared state lives in a singleton `SmartCampusStore`, so the mutable in-memory maps survive across requests without being duplicated per request. Because multiple clients can hit the API at the same time, the store uses `ConcurrentHashMap` for lookup safety and synchronized mutation methods for operations that update several structures together, such as creating a sensor and attaching its ID to a room. That avoids race conditions and orphaned relationships.

#### 1.2 Why hypermedia matters

Hypermedia is valuable because it lets the API describe how clients should move through the system at runtime instead of forcing them to hard-code every URL from static documentation. A discovery response that advertises the `rooms` and `sensors` collections makes the API more self-descriptive, reduces coupling between client and server, and simplifies version changes because the server can expose new links without breaking clients that follow the published navigation model.

### Part 2

#### 2.1 IDs only versus full room objects

Returning only room IDs reduces payload size and can be efficient when clients just need a list of references. The trade-off is that clients then need extra follow-up requests to obtain capacity, room name, or sensor assignments. Returning full room objects costs more bandwidth, but it reduces client-side orchestration and is usually better for list screens or dashboards that need immediate context. In this coursework, returning full room objects is reasonable because rooms are small objects and the extra metadata improves usability.

#### 2.2 Is DELETE idempotent?

Yes. `DELETE /rooms/{roomId}` is idempotent in this implementation because repeating the same request does not create new side effects after the first successful deletion. If the room is deleted once, future identical deletes still leave the server state with that room absent, even if the API responds with `404 Not Found`. Likewise, if the room still has sensors attached, repeated delete attempts continue to return `409 Conflict` while leaving the server state unchanged. Idempotency is about stable server state, not identical response bodies.

### Part 3

#### 3.1 What happens when `@Consumes(application/json)` is violated?

If a client sends `text/plain` or another unsupported media type to a method annotated with `@Consumes(MediaType.APPLICATION_JSON)`, JAX-RS does not invoke the resource method. Instead, the runtime rejects the request during request-body processing and returns `415 Unsupported Media Type`. That behavior protects the resource from having to manually inspect unsupported payload formats and keeps content negotiation consistent.

#### 3.2 Why use a query parameter for filtering?

Filtering is best modeled as an optional refinement of a collection resource, not as a brand-new resource identity. `GET /sensors?type=CO2` keeps the resource as “the sensors collection” and expresses `type` as search criteria. It is easier to combine with other filters later, easier to cache conceptually, and closer to how clients expect search APIs to behave. A path like `/sensors/type/CO2` makes the filter look like a different sub-resource rather than a view over the same collection.

### Part 4

#### 4.1 Benefits of the sub-resource locator pattern

The sub-resource locator pattern keeps nested concerns local to the part of the API that owns them. `SensorResource` remains focused on sensor registration and retrieval, while `SensorReadingResource` handles reading history and append operations. That separation reduces controller bloat, keeps the code easier to test, and scales better as the API grows deeper. Without sub-resources, a single controller would accumulate every nested route and become much harder to reason about.

### Part 5

#### 5.2 Why `422 Unprocessable Entity` is more accurate than `404`

`422 Unprocessable Entity` is semantically stronger here because the request URI itself is valid and the JSON payload is structurally valid, but the payload contains a broken business reference. The problem is not that `/api/v1/sensors` is missing; the problem is that the submitted `roomId` cannot be resolved. A `404` typically describes a missing target resource identified by the request URL, so it is less precise in this case.

#### 5.4 Why stack traces must not be exposed

Raw stack traces leak internal implementation details that attackers can use for reconnaissance. They can reveal package names, class names, framework versions, library choices, method names, control-flow hints, and sometimes filesystem paths or environment-specific details. That information lowers the cost of targeted attacks because it helps an attacker infer how the application is built and where weak points may exist.

#### 5.5 Why logging belongs in filters

Logging is a cross-cutting concern, so filters are the right place for it. A request/response filter guarantees that every endpoint is logged consistently, including error responses and future endpoints added later. If logging were copied into each resource method, the code would become repetitive, easy to forget, and harder to maintain when the logging format changes.
