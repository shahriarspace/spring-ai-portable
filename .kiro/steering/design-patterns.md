---
inclusion: fileMatch
fileMatchPattern: "src/**/*.java"
---

# Design patterns: use the Spring or Java form first

Before writing a class, name the force: what varies, what repeats, what must stay out of the domain. Use a pattern only when it deletes a branch or duplicate, and it has two concrete uses or a real boundary. Record pattern choices in the plan or commit, not in code comments.

## Common patterns

| Pattern | Use this | Avoid |
| --- | --- | --- |
| Factory | `@Bean` methods, `ObjectProvider<T>`, static `of(...)`/`from(...)` on records | One-product factory classes |
| Builder | Record compact constructor; Spring builders (`RestClient.builder()`, `ProblemDetail.forStatus`) | Lombok `@Builder` on domain types |
| Singleton | Default Spring bean scope | Static `getInstance()` |
| Prototype | Record copy via a `with` method | `clone()` |
| Adapter | Infrastructure adapter implementing a port; MapStruct | Provider types leaking into application code |
| Bridge/Strategy | One port, several adapters chosen by property or injected list/map | Inheritance trees or type-tag switches |
| Composite | Sealed interface tree; Actuator composite health contributors | `instanceof` chains |
| Decorator | AOP, servlet filters, delegating bean marked `@Primary` | Subclassing to add behavior |
| Facade | Package API or use-case class exposing a boundary | Exposing internal types |
| Chain of Responsibility | `SecurityFilterChain`, `Filter`, ordered handlers, Spring AI advisors | One giant nested-if method |
| Command | A record command plus one handler bean | Generic `execute(Map)` commands |
| Observer | `@EventListener`, `@TransactionalEventListener` | Hand-written listener registries |
| State | Sealed interface plus records and exhaustive `switch` | Status strings and `if` ladders |
| Template Method | Spring templates and clients (`RestClient`, `JdbcClient`, `TransactionTemplate`) | Abstract base classes |

Prefer value objects as records. Use `Optional` or sealed result types instead of exceptions for expected outcomes.

## Application rules

- **Service layer:** one application use-case class per business action; controllers call it, never repositories.
- **Repository:** Spring Data interface; use a port/adapter boundary only when provider or domain independence requires it.
- **DTO and mapper:** records at API boundaries; MapStruct between API, domain, and persistence types.
- **Gateway/anti-corruption layer:** one adapter per external system, translating provider models into local types.
- **Transactions:** `@Transactional` on use-case methods; keep AI/HTTP calls outside transactions.
- **Ports and adapters:** domain and application depend on ports; frameworks sit in adapters/configuration.

## Integration rules

- Always set client timeouts.
- Retry only idempotent calls, with a bound.
- Use Spring configuration, Actuator health, structured logs, and Micrometer metrics before building custom infrastructure.
- Use Spring AI advisors for cross-cutting chat concerns: sessions, retrieval, tool calling.
- Do not add agents, sagas, CQRS, event sourcing, or multi-agent orchestration without a real requirement and recorded decision.

## Reject on sight

`BaseService`, `Manager`, `Helper`, or `Utils` dumping grounds; static singletons; service locators; stringly-typed status codes; reflection that hides authorization or policy; speculative abstractions added "for later"; provider SDK types in controllers or application services.
