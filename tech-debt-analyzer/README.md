# AI-Powered Technical Debt Analyzer — Backend (Java / Spring Boot)

A REST backend that scans a Java codebase — either an uploaded zip or a
GitHub repository URL — computes static code-quality metrics, flags
technical-debt "smells", optionally enriches findings with an AI (local
Ollama) semantic code review, and scores the overall debt with an
estimated remediation-hour cost.

## Stack

- Java 21, Spring Boot 3.3
- Spring Security + JWT (stateless; tokens are validated, not issued, by this service)
- Spring Data JPA + Hibernate
- MySQL
- GitHub repository scanner (JGit shallow clone)
- AI integration via a local/self-hosted [Ollama](https://ollama.com) server
- REST APIs + Swagger/OpenAPI (springdoc)
- Global exception handling + Bean Validation
- JUnit 5 unit/integration tests
- Postman collection

## What it detects

| Check | How |
|---|---|
| Long methods | JavaParser AST line-count per method |
| God classes | Line-count per class |
| High cyclomatic complexity | McCabe complexity via AST decision-point counting |
| Deep nesting | Max block nesting depth per method |
| Too many parameters | Parameter count per method |
| Duplicate code | Normalized-line block hashing across all files |
| Empty catch blocks | AST catch-clause body check |
| Missing Javadoc | Public class Javadoc presence |
| TODO/FIXME/HACK comments | Comment-text regex scan |
| Outdated/risky dependencies | `pom.xml` heuristic scan (SNAPSHOT versions, known EOL libraries) |
| **AI semantic findings** | The riskiest files (by static score) are sent to a local **Ollama** model for a semantic review — catching confusing logic, poor abstractions, and architectural smells a linter would miss |

All findings are scored and rolled into a single **0–100 debt score** plus
an estimated total remediation effort in developer-hours.

> **Note:** this code was written and reviewed carefully but could not be
> compiled or test-run in the authoring sandbox (no network access to
> Maven Central). Run `mvn clean test` in your own environment first — if
> anything doesn't build, it's most likely a dependency-version mismatch
> in `pom.xml` (e.g. the `springdoc`/`jjwt`/`jgit` versions), easily fixed
> by bumping to the latest release compatible with Spring Boot 3.3 / Java 21.

## Requirements

- Java 21+
- Maven 3.8+
- MySQL 8+ (a database is auto-created on first run if it doesn't exist)
- (Optional, for AI review) A locally running [Ollama](https://ollama.com) server with a model pulled, e.g. `ollama pull llama3.1`

## Authentication

This API is protected end-to-end by **stateless JWT validation** — there is
**no login endpoint**. Every `/api/**` request must carry a valid
`Authorization: Bearer <token>` header, signed with the shared secret
configured in `security.jwt.secret` (env var `JWT_SECRET`). This mirrors a
common production setup where an external identity provider (Auth0,
Cognito, Keycloak, your own auth service, etc.) issues tokens and this
service only needs to verify them.

For **local development and testing**, a small CLI utility is included to
mint a compatible token without standing up a real IdP:

```bash
export JWT_SECRET=$(openssl rand -base64 32)   # must match the running server's secret

mvn compile exec:java \
  -Dexec.mainClass=com.techdebt.analyzer.security.JwtTokenGenerator \
  -Dexec.args="$JWT_SECRET myuser 24"
# prints a signed JWT valid for 24 hours, subject "myuser"
```

Use the printed token as `Authorization: Bearer <token>` on every request
(the Postman collection has a `jwt_token` collection variable for this).

`/swagger-ui/**`, `/v3/api-docs/**`, and `/actuator/health` are public and
don't require a token.

## Setup

```bash
# 1. Start MySQL (or point at an existing instance)
export DB_URL=jdbc:mysql://localhost:3306/techdebt?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true
export DB_USERNAME=root
export DB_PASSWORD=yourpassword

# 2. Set the JWT secret (must be Base64-encoded, >= 256 bits)
export JWT_SECRET=$(openssl rand -base64 32)

# 3. (Optional) enable AI-powered semantic review via a local Ollama server
export OLLAMA_ENABLED=true
export OLLAMA_URL=http://localhost:11434/api/chat
export OLLAMA_MODEL=llama3.1

# 4. Build
mvn clean package

# 5. Run
java -jar target/analyzer-1.0.0.jar
# or, for development:
mvn spring-boot:run
```

The service starts on `http://localhost:8080`.

To disable AI review entirely (pure static analysis, no external calls):

```bash
export OLLAMA_ENABLED=false
```

## API

Interactive docs: `http://localhost:8080/swagger-ui.html`
Raw OpenAPI JSON: `http://localhost:8080/v3/api-docs`

| Method | Path | Description |
|---|---|---|
| POST | `/api/analysis/upload` | Upload a zipped Java codebase and run a full scan |
| POST | `/api/analysis/github` | Shallow-clone a GitHub repo by URL and run a full scan |
| GET | `/api/analysis` | List all past analyses, most recent first |
| GET | `/api/analysis/{id}` | Full summary (top issues, worst files) for one run |
| GET | `/api/analysis/{id}/issues` | Paginated, severity-filterable issue listing |
| DELETE | `/api/analysis/{id}` | Delete a stored analysis |
| GET | `/api/analysis/{id}/report` | Download a Markdown report |

```bash
# Upload a zip
curl -F "file=@myproject.zip" -F "projectName=My Project" \
     -H "Authorization: Bearer $TOKEN" \
     http://localhost:8080/api/analysis/upload

# Scan a GitHub repo directly
curl -X POST http://localhost:8080/api/analysis/github \
     -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
     -d '{"repoUrl":"https://github.com/owner/repo","branch":"main"}'
```

A ready-to-import [Postman collection](./postman/ai-technical-debt-analyzer.postman_collection.json)
covers every endpoint, with `base_url` and `jwt_token` collection variables.

## Configuration

All thresholds live in `application.properties` under `analyzer.thresholds.*`
and can be overridden via environment variables, e.g.:

```bash
export ANALYZER_THRESHOLDS_LONGMETHODLINES=40
export ANALYZER_THRESHOLDS_MAXCYCLOMATICCOMPLEXITY=8
```

Key environment variables:

| Variable | Purpose | Default |
|---|---|---|
| `DB_URL` / `DB_USERNAME` / `DB_PASSWORD` | MySQL connection | `jdbc:mysql://localhost:3306/techdebt...` / `root` / *(empty)* |
| `JWT_SECRET` | Base64 HMAC secret used to validate Bearer tokens | *(placeholder — change before deploying)* |
| `JWT_ISSUER` | Required `iss` claim on incoming tokens | `tech-debt-analyzer` |
| `OLLAMA_ENABLED` | Turn AI semantic review on/off | `true` |
| `OLLAMA_URL` | Ollama chat endpoint | `http://localhost:11434/api/chat` |
| `OLLAMA_MODEL` | Model name to use | `llama3.1` |
| `GITHUB_TOKEN` | Default PAT for private repo scans (per-request `token` overrides it) | *(empty)* |

## Running the tests

```bash
mvn test
```

Tests run against an in-memory H2 database (MySQL-compatible mode) and a
fixed test JWT secret, so no external services are required. AI review is
disabled in the test profile.

## Project layout

```
src/main/java/com/techdebt/analyzer/
├── config/        # thresholds, Ollama/GitHub/JWT settings, OpenAPI, Security
├── controller/     # REST endpoints
├── dto/            # API request/response shapes
├── exception/      # centralized error handling
├── model/          # JPA entities (AnalysisResult, DebtIssue, FileMetrics)
├── repository/     # Spring Data repositories
├── security/        # JwtService, JwtAuthenticationFilter, JwtTokenGenerator (dev CLI)
└── service/        # the actual analysis engine
    ├── CodeAnalysisService.java        # orchestrator (zip upload + GitHub scan)
    ├── ComplexityCalculatorService.java # cyclomatic complexity / nesting
    ├── DuplicationDetectorService.java  # cross-file duplicate detection
    ├── DependencyCheckService.java      # pom.xml heuristics
    ├── AIInsightService.java            # Ollama semantic review
    ├── ScoringService.java              # 0-100 debt score + effort estimate
    ├── ProjectExtractionService.java    # safe zip extraction
    ├── GitHubRepositoryService.java     # shallow git clone for repo scans
    └── ReportGeneratorService.java      # Markdown report rendering
```

## Extending it

- **Real dependency/CVE scanning:** swap `DependencyCheckService`'s
  heuristics for a call to OWASP Dependency-Check or Snyk's API.
- **Async scans:** for very large repos, move `analyzeUploadedProject` /
  `analyzeGitHubProject` onto an `@Async` method or a job queue and poll
  `GET /api/analysis/{id}` for status.
- **Real identity provider:** swap the `JwtTokenGenerator` dev utility for
  actual OAuth2/OIDC token issuance (Auth0, Cognito, Keycloak) — the
  validation-only `JwtAuthenticationFilter` needs no changes as long as the
  signing key and issuer match.
- **Trend tracking:** the schema already stores every run — a `GET
  /api/analysis?projectName=X` trend endpoint is a natural next step.
