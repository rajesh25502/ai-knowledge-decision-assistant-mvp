# AI Knowledge & Decision Assistant (MVP)

Java 21 + Spring Boot 3.4.5 multi-tenant PDF knowledge assistant.

## Features
- Organization registration/login with BCrypt password hashing and signed JWTs.
- Tenant-scoped PDF indexing and retrieval; assistant tokens are separate from admin JWTs.
- PDF validation: PDF extension, 10 MB and 20-page limits; 10-document cap.
- Page-aware text extraction with Apache PDFBox and chunk indexing.
- Keyword retrieval scoped to the assistant's organization.
- A separate deterministic System 1 decision component with parallel evidence checks.
- Optional OpenAI answer synthesis; without an API key, retrieved evidence is returned transparently.
- Public assistant page and iframe embed URL.

## Run
Prerequisites: Java 21, Maven.
1. Copy `.env.example` to `.env` and set secrets/API key. Export variables in your shell.
2. `mvn spring-boot:run`
3. API runs at `http://localhost:8080`. H2 file database is used by default.
4. Open `/assistant/ASSISTANT_TOKEN` after registering an organization and retrieving its assistant token.

## Main API
- `POST /api/auth/register` `{ "name":"Org A", "email":"a@example.com", "password":"password123" }`
- `POST /api/auth/login` `{ "email":"a@example.com", "password":"password123" }`
- Authenticated admin requests: `Authorization: Bearer <JWT>`
- `POST /api/documents` multipart field `file`
- `GET /api/documents`
- `DELETE /api/documents?name=policy.pdf`
- `GET /api/assistant`
- `POST /api/assistant/regenerate`
- Public: `POST /api/ask` `{ "assistantToken":"...", "question":"..." }`
- `GET /api/public/assistant/{token}`

## Architecture / data flow
Visitor -> assistant token validation -> organization lookup -> tenant-filtered chunk retrieval -> System 1 evidence checks -> LLM grounded answer -> source list.
Admin -> JWT authentication -> organization ID from verified JWT -> tenant-scoped document APIs.

## System 1 design
`DecisionEngine` is intentionally separate from LLM generation. It executes independent evidence-presence checks concurrently and returns typed structured output. It does **not** claim eligibility from missing thresholds. Extend it with policy-specific Choice, Boolean and Score evaluators after parsing explicit policy rules from documents. The LLM receives this structured result and may explain it, but cannot override it.

## Test / demo checklist
- Create Org A and Org B with different emails.
- Upload different PDF policies under each tenant.
- Ask each assistant a question whose answer exists only in its own PDF.
- Ask a question absent from the knowledge base and verify `NOT_FOUND`.
- Try an invalid assistant token.
- Verify that a visitor token cannot call authenticated document endpoints.
- Demonstrate multi-condition scholarship questions and explain the independent checks.

## Important MVP limitations
This is a starter implementation, not production-ready. Before submission/deployment:
- Add integration tests for cross-tenant isolation, auth, upload limits, and retrieval.
- Replace keyword retrieval with hybrid BM25 + embeddings/vector search and add OCR for scanned PDFs.
- Add robust JWT library/rotation, rate limits, refresh/logout, CORS/CSRF policy, audit logs, and secret management.
- Add document metadata table and transactional replacement semantics; current chunk storage is intentionally minimal.
- Add real policy-rule extraction and typed rule definitions; current decision checks are evidence-presence demonstrations, not a general rules engine.
- Add React dashboard and usage analytics; the included HTML is a minimal public chat demonstration.
- Configure PostgreSQL for production and use private object storage for original PDFs.
- Add request-level error response handling and OpenAPI documentation.
