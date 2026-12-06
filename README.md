# AI Knowledge & Decision Assistant (MVP)

Java 17 + Spring Boot 3.4.5 multi-tenant PDF knowledge assistant.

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
Prerequisites: Java 17, Maven.
1. Copy `.env.example` to `.env` and set secrets/API key. Export variables in your shell.
2. `mvn spring-boot:run`
3. API runs at `http://localhost:8080`.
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
PDF → Text chunks → Embeddings → Vector database → Semantic retrieval → DecisionEngine → LLM → Answer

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

