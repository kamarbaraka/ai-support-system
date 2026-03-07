# Enterprise Java LLM Client

## Goal
Implement an **enterprise-grade Java LLM client**.

---

## Task
Implement an **LLM client** in the package:

`com.jaiagent.agent.llm`

The client must:

- Accept the following inputs:
  - `prompt: String`
  - `rules: String`
  - `model: String`
- Send a request to the specified LLM provider API.
- Return a **structured JSON response object**.

The LLM client must dynamically select the provider endpoint based on the `model` argument.

Example model identifiers:

openai:gpt-4o  
anthropic:claude-3  
local:llama3

---

# Architecture Requirements

Follow **Clean Architecture**.

Use the following layers and package structure:

com.jaiagent.agent.llm  
 ├── api  
 │    └── LlmClient.java  
 │  
 ├── domain  
 │    ├── LlmRequest.java  
 │    ├── LlmResponse.java  
 │    └── ModelProvider.java  
 │  
 ├── data  
 │    ├── provider  
 │    │     ├── OpenAiProvider.java  
 │    │     ├── AnthropicProvider.java  
 │    │     └── LocalProvider.java  
 │    │  
 │    └── transport  
 │          └── NettyHttpClient.java  
 │  
 ├── util  
 │    ├── JsonUtil.java  
 │    ├── RetryPolicy.java  
 │    └── CorrelationId.java  
 │  
 └── config  
      └── LlmConfiguration.java  

Rules:

- Strict separation of concerns.
- Single source of truth for configuration.
- Composition over inheritance.
- No circular dependencies between layers.

---

# Technology Requirements

Use **enterprise-grade Java tooling**.

### Networking

- Netty HTTP Client
- Non-blocking async requests

### JSON

- DSL-JSON

### Logging

- SLF4J
- LMAX Disruptor async logging

### Configuration

Centralized configuration via `LlmConfiguration`.

No hardcoded endpoints, API keys, or retry policies.

---

# Error Handling Requirements

Implement a **centralized error system**.

Define typed errors:

NetworkError  
ValidationError  
AuthorizationError  
SystemError  
UnknownError  

Errors must:

- be structured
- include correlation ID
- contain human-readable message
- avoid exposing stack traces
- be safe for client consumption

Example error response:

{
  "status": "error",
  "errorType": "network",
  "message": "Unable to reach AI service. Please try again shortly.",
  "correlationId": "abc-123"
}

---

# Observability & Resilience

### Correlation IDs

Each request must include header:

X-Correlation-ID

### Structured Logging Fields

timestamp  
severity  
correlationId  
component  
message  

### Retry Logic

maxRetries = 3  
backoff = exponential  

### Graceful Degradation

Handle:

- API timeouts
- partial responses
- provider outages

---

# MCP Support

Where supported by the provider, integrate **Model Context Protocol (MCP)** for structured prompting.

Fallback to standard REST requests when MCP is unavailable.

---

# Response Format

Example success response:

{
  "status": "success",
  "model": "openai:gpt-4o",
  "output": "...LLM text response...",
  "tokensUsed": 1234,
  "latencyMs": 430,
  "correlationId": "abc-123"
}

------------------------------------------------------------------------

# Testing Requirements

Testing must follow enterprise-grade testing practices.

Frameworks:

-   JUnit 5
-   Mockito
-   Testcontainers

## Unit Tests

Each domain and utility component must include unit tests.

Examples:

RetryPolicyTest\
JsonUtilTest\
LlmRequestTest

Unit tests must:

-   mock external dependencies
-   validate error handling
-   verify retry behavior
-   verify structured JSON output

## Integration Tests

Integration tests must validate:

-   Netty HTTP client behavior
-   provider API integration
-   DSL‑JSON serialization/deserialization

Example structure:

src/test/java/com/jaiagent/agent/llm

unit - RetryPolicyTest.java - JsonUtilTest.java - LlmRequestTest.java

integration - OpenAiProviderIntegrationTest.java -
NettyHttpClientIntegrationTest.java

## Mock Provider Tests

Providers must support mock mode so tests run without external APIs.

Example:

MockOpenAiProvider\
MockAnthropicProvider

## Coverage Targets

-   80% overall coverage
-   90% domain logic coverage

Tests must run deterministically and within CI pipelines.

------------------------------------------------------------------------

# Code Quality Constraints

- Maximum **500 lines per source file**
- No duplicated logic
- Reusable abstractions
- Predictable flow
- Centralized cross-cutting concerns

---

# Deliverables

1. Full package structure  
2. All Java classes  
3. Example usage code  
4. Maven dependencies  
5. Sample configuration file  
6. Example structured logs  

---

# Expected Result

The implementation must feel:

- cohesive  
- maintainable  
- production-ready  
- enterprise-grade