# Architecture

```
Client HTTP
  -> CorrelationIdFilter           ajoute X-Correlation-ID aux logs
  -> Chaîne Spring Security        CORS, limitation de débit, vérification du JWT
  -> Contrôleur                    ExecutionTimeAspect
  -> Service (interface) -> impl   LoggingAspect (valeurs sensibles masquées)
  -> Repository                    RepositoryAuditAspect
  -> PostgreSQL                    schéma géré par Flyway
```

- Les contrôleurs dépendent des interfaces de service et répondent toujours avec `ApiResponse<T>`.
- Les DTO sont des records ; les entités ne sortent jamais de la couche service.
- Les erreurs sont des `ProblemDetail` dans la même enveloppe.
- Des tests ArchUnit font respecter les couches.
