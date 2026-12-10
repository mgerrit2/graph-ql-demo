# Overview

## Project features
- Crud with GrahQL
- Sample of paging with GrapQL
### Also
- JPA auditing
- Redis caching

## GraphQL overview
GraphQL's biggest advantage is **client-driven data fetching**—instead of the server dictating fixed data shapes across many endpoints, clients ask for the exact fields and nested relationships they need in a single request.

---

### Key Advantages of GraphQL

* **Eliminates Over-fetching and Under-fetching:** Clients request only the fields they actually render, preventing bloated payloads (over-fetching) and avoiding a cascade of round-trips to assemble related data (under-fetching).
* **Single Endpoint & Aggregated Data:** A single `/graphql` endpoint can resolve and combine data from multiple microservices, REST APIs, or databases behind the scenes, simplifying client networking.
* **Strongly Typed Schema & Built-in Documentation:** Every type, field, and argument is defined in a schema. Tools like GraphiQL or Apollo Sandbox use introspection to auto-generate interactive docs and autocomplete.
* **Frontend & Backend Decoupling (Rapid Iteration):** UI teams can add or change requested fields in queries without waiting for backend engineers to create or modify REST endpoints.
* **Easier API Evolution Without Versioning:** Fields can be added without breaking existing queries, and outdated fields can be marked `@deprecated` with migration guidance instead of forcing `/v1`, `/v2`, and `/v3` URLs.
* **Real-Time Updates via Subscriptions:** Built-in support for subscriptions lets clients push event-driven updates (such as chat messages, live scores, or status changes) over persistent connections like WebSockets.

---

### GraphQL vs. REST at a Glance

| Aspect | GraphQL | REST |
| --- | --- | --- |
| **Data Fetching** | Client specifies exact fields and nested graphs | Server defines fixed response shapes per resource |
| **Endpoints** | Typically a single endpoint (e.g., `/graphql`) | Multiple resource-oriented endpoints (e.g., `/users`, `/posts`) |
| **Round-Trips** | Often 1 query for nested/related data | Frequently multiple requests or custom BFF/query params |
| **Type System & Docs** | Mandatory schema + introspection | OpenAPI/Swagger is optional and separate |
| **Caching** | Harder with HTTP caches (often `POST` requests) | Straightforward via standard HTTP caching (`GET`, `ETag`, `Cache-Control`) |

---

### Practical Nuance (Trade-offs to Keep in Mind)

GraphQL shines in **complex UIs, mobile apps with tight bandwidth, and multi-source aggregation**, 
but it adds complexity around **query cost/depth limiting** (to prevent expensive nested queries), 
**N+1 query resolution** (typically solved with DataLoader batching), and **HTTP caching** compared to straightforward CRUD REST APIs.

## Query graphql

### Database model overview

![uml-graph-ql-demo.jpg](images/uml-graph-ql-demo.jpg)

### Sample query person
```graphql
query MyQuery {
    persons {
        firstname
        lastname
    }
    personById(id: "1") {
        firstname
    }
}
```
#### Hoppscotch
##### Query
```graphql
query PersonQuery {
    persons {
        firstname
        lastname
    }
}
```

##### Create
###### Query
```graphql
mutation CreatePerson($input: PersonInput!) {
    createPerson(input: $input) {
        firstname
        lastname
        active
        email
    }
}
```
###### Variables
```json
{
    "input": {
    "firstname": "Marcus",
    "lastname": "Tullius",
    "active": true,
    "email": "marcus.tullius@example.com"
    }
}
```
##### update
###### Query
```graphql
mutation UpdatePerson($id: ID!, $input: PersonInput!) {
    updatePerson(id: $id, input: $input) {
        firstname
        lastname
        active
        email
    }
}
```
###### Variables
```json
{
  "id": "1",
  "input": {
    "firstname": "John",
    "lastname": "Doe Updated",
    "active": true,
    "email": "john.doe@example.com"
  }
}
```

##### delete
###### Query
```graphql
mutation DeletePerson($id: ID!) {
    deletePerson(id: $id)
}
```
###### Variables
```json
{
  "id": "4"
}
```


##### Paging in graphQL

###### json
``` GraphQL
"Relay-style connection wrapper for paginated Person results."
type PersonConnection {
    edges: [PersonEdge!]!
    pageInfo: PageInfo!
}

"Represents a single person item and its cursor within a PersonConnection."
type PersonEdge {
    cursor: String!
    node: Person!
}

"Cursor pagination metadata describing available adjacent pages."
type PageInfo {
    "True if more items exist after endCursor when paginating forward."
    hasNextPage: Boolean!
    "True if more items exist before startCursor when paginating backward."
    hasPreviousPage: Boolean!
    "Cursor of the first item in the current page."
    startCursor: String
    "Cursor of the last item in the current page."
    endCursor: String
}

type Query {

    """
    Returns a cursor-paginated connection of persons.
    Supports forward pagination (first/after) and backward pagination (last/before).
    """
    persons(
        "Number of items to fetch from the start (defaults to 5)."
        first: Int = 5
        "Cursor to fetch items after (forward pagination)."
        after: String
        "Number of items to fetch from the end (backward pagination)."
        last: Int
        "Cursor to fetch items before (backward pagination)."
        before: String
    ): PersonConnection!

    "Returns a single person by ID, or null if not found."
    personById(
        "Unique identifier of the person."
        id: ID!
    ): Person



}

```


###### controller
``` java
@QueryMapping(name = PERSONS_STRING)
public Window<PersonRequestDto> getPersons(ScrollSubrange subrange) {
    return personsSv.findAll(subrange);
}
``` 
###### service
``` java

    @Transactional(readOnly = true)
    public CachedPersonWindow findAllCached(ScrollSubrange subrange) {
        return CachedPersonWindow.from(findAll(subrange));
    }

    /**
     * Executes a cursor/scroll-paginated query for persons and maps each item to a DTO.
     */
    @Transactional(readOnly = true)
    public Window<PersonRequestDto> findAll(ScrollSubrange subrange) {

        // Reads the requested page size,end default to 20 records
        int limit = subrange.count().orElse(5);

        // Extracts the cursor/scroll position from the subrange, defaulting to offset 0
        ScrollPosition position = subrange.position()
                .orElse(ScrollPosition.offset());

        // Scroll pagination relies on a consistent, unique sort order
        // so pages don't skip or repeat rows as you move forward/backward.
        Sort sort = Sort.by(Sort.Direction.ASC, "id");

        // Creates an empty PersonEntity probe and configures
        // ExampleMatcher.matching().withIgnorePaths("active", "version").
        ExampleMatcher matcher = ExampleMatcher.matching()
                .withIgnorePaths("active", "version");

        // Fluent query execution
        Window<PersonEntity> entityWindow = personRs.findBy(
                Example.of(new PersonEntity(), matcher),
                query -> query
                        .sortBy(sort)
                        .limit(limit)
                        .scroll(position)
        );

        return entityWindow.map(personMapper::toResponseDto);
    }
```

## JPA auditing implementation
### Config 
``` java
package com.graph.ql.graph_ql_demo.config;

import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.serializer.GenericJacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import tools.jackson.databind.jsontype.BasicPolymorphicTypeValidator;
import tools.jackson.databind.jsontype.PolymorphicTypeValidator;

import java.time.Duration;

@Configuration
@EnableCaching
public class RedisCacheConfig {

    @Bean
    public RedisCacheConfiguration cacheConfiguration() {
        PolymorphicTypeValidator validator = BasicPolymorphicTypeValidator.builder()
                .allowIfSubType("org.springframework.data.domain.")
                .allowIfSubType("com.graph.ql.graph_ql_demo.")
                .allowIfSubType("java.util.")
                .allowIfSubType("java.time.")
                .build();

        GenericJacksonJsonRedisSerializer serializer = GenericJacksonJsonRedisSerializer.builder()
                .enableDefaultTyping(validator)
                .build();

        return RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(Duration.ofMinutes(10))
                .serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(serializer));
    }

}
```

### Entity annotation for auditing
``` java
    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @CreatedBy
    @Column(name = "created_by", length = 50, updatable = false)
    private String createdBy;

    @LastModifiedDate
    @Column(name = "updated_at")
    private OffsetDateTime updatedAt;

    @LastModifiedBy
    @Column(name = "last_modified_by", length = 50)
    private String lastModifiedBy;

    @Builder.Default
    @Version
    @Column(name = "record_version")
    private long version = 0L;
```

## Redis implementation
``` java
package com.graph.ql.graph_ql_demo.config;

import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.serializer.GenericJacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import tools.jackson.databind.jsontype.BasicPolymorphicTypeValidator;
import tools.jackson.databind.jsontype.PolymorphicTypeValidator;

import java.time.Duration;

@Configuration
@EnableCaching
public class RedisCacheConfig {

    @Bean
    public RedisCacheConfiguration cacheConfiguration() {
        PolymorphicTypeValidator validator = BasicPolymorphicTypeValidator.builder()
                .allowIfSubType("org.springframework.data.domain.")
                .allowIfSubType("com.graph.ql.graph_ql_demo.")
                .allowIfSubType("java.util.")
                .allowIfSubType("java.time.")
                .build();

        GenericJacksonJsonRedisSerializer serializer = GenericJacksonJsonRedisSerializer.builder()
                .enableDefaultTyping(validator)
                .build();

        return RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(Duration.ofMinutes(10))
                .serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(serializer));
    }

}
```


## JMeter
- the folder of the load test result:load-test

### Running jmeter in project
jmeter.sh

#### report directory
graph-ql-demo\load-test\run1

### Running jmeter in docker container
jmeter-with-docker.sh
#### report directory
graph-ql-demo\load-test\run1

## Graphql
[Graphql ui](http://localhost:8080/graphiql)
