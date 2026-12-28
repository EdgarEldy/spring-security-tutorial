# Architecture

```
HTTP client
  -> CorrelationIdFilter           adds X-Correlation-ID to the logs
  -> Spring Security filter chain  CORS, rate limit, JWT verification
  -> Controller                    ExecutionTimeAspect
  -> Service interface -> impl     LoggingAspect (sensitive values masked)
  -> Repository                    RepositoryAuditAspect
  -> PostgreSQL                    schema owned by Flyway
```

- Controllers depend on service interfaces and always answer with `ApiResponse<T>`.
- DTOs are records; entities never leave the service layer.
- Errors are `ProblemDetail` objects inside the same envelope.
- ArchUnit tests enforce the layering.
