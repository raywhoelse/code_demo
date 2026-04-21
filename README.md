# Config Impact Demo

Java 17 + Spring Boot 3.5 demo for configuration change impact analysis.

## What it demonstrates

- Parse YAML and `.properties` configuration files.
- Compare old and new config files.
- Scan Java source code for:
  - `@Value("${...}")`
  - `@ConfigurationProperties`
  - `Environment#getProperty`
  - `@ConditionalOnProperty`
- Match changed config keys with direct code usages.
- Produce JSON and Markdown impact reports.

## Run

```bash
mvn spring-boot:run
```

Then open:

```bash
curl http://localhost:18080/api/config-impact/sample
```

Or analyze custom files:

```bash
curl -X POST http://localhost:18080/api/config-impact/analyze \
  -H 'Content-Type: application/json' \
  -d '{
    "oldConfigFile": "/absolute/path/application-old.yml",
    "newConfigFile": "/absolute/path/application-new.yml",
    "sourceRoot": "/absolute/path/src/main/java"
  }'
```

## Next steps for production use

- Add Spring Boot `spring-configuration-metadata.json` scanning from dependency jars.
- Add Bean dependency propagation from properties classes to services/controllers/jobs/listeners.
- Add method-level call graph.
- Add AI as a report enhancement layer, using this demo's structured JSON as input.

## Code impact demo cases

The `com.example.configimpact.demo.order` package contains several small cases
for `/api/code-impact/analyze`:

- Service impact: modify `OrderApplicationService#createOrder` or `markPaid`.
- Service-to-service caller impact: `SettlementService` and `OrderQueryService`
  call `OrderApplicationService`.
- Public method impact: modify `MoneyUtils#applyDiscount`.
- DTO impact: modify `OrderRequest` or `OrderSummary`.
- Controller impact: modify `OrderController` mappings under `/demo/orders`.
- Constant impact: modify `OrderConstants#STATUS_PAID` or `DEFAULT_CURRENCY`.
