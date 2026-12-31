package com.placementos.config;

import com.placementos.entity.SkillCategory;
import com.placementos.entity.SkillPriorityTier;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Immutable Phase 7A reference catalogue for career roles, canonical skills,
 * prerequisite DAG edges, and role-to-skill requirements.
 *
 * Skill names intentionally match canonical names in SkillMatchingEngine so
 * resume evidence maps cleanly in Phase 7B without duplicating vocabularies.
 */
public final class CareerCatalogDefinitions {

    private CareerCatalogDefinitions() {
    }

    public record RoleDef(
            String code,
            String name,
            String tagline,
            String description,
            int dsaTargetPoints,
            int displayOrder
    ) {
    }

    public record SkillDef(
            String slug,
            String name,
            SkillCategory category,
            String description,
            int estimatedHours,
            String resourceHint,
            boolean coreCs
    ) {
    }

    public record PrerequisiteDef(String skillSlug, String prerequisiteSlug) {
    }

    public record RoleRequirementDef(
            String roleCode,
            String skillSlug,
            int requiredLevel,
            double weight,
            SkillPriorityTier priorityTier,
            boolean required
    ) {
    }

    public static final List<RoleDef> ROLES = List.of(
            new RoleDef(
                    "JAVA_BACKEND",
                    "Java Backend Developer",
                    "APIs, Spring ecosystem, databases, and scalable services.",
                    "Build production-ready backend systems with Java, Spring Boot, relational databases, REST APIs, testing, and containerization.",
                    100,
                    1
            ),
            new RoleDef(
                    "FRONTEND",
                    "Frontend Developer",
                    "Modern React interfaces, accessibility, state, and web performance.",
                    "Craft responsive, accessible, and fast web applications using HTML, CSS, JavaScript, TypeScript, React, and modern build tooling.",
                    60,
                    2
            ),
            new RoleDef(
                    "FULL_STACK",
                    "Full Stack Developer",
                    "End-to-end web products across frontend, APIs, and data layers.",
                    "Deliver complete web features spanning React UIs, RESTful backend services, relational/document databases, authentication, and deployment.",
                    80,
                    3
            ),
            new RoleDef(
                    "SDE",
                    "Software Development Engineer",
                    "Strong DSA, core CS fundamentals, and reliable software engineering.",
                    "Prepare for product-company SDE roles emphasizing algorithms, data structures, OOP, OS, DBMS, networking, and clean system design.",
                    150,
                    4
            ),
            new RoleDef(
                    "DATA_ANALYST",
                    "Data Analyst",
                    "SQL, Python analytics, dashboards, and decision-ready insights.",
                    "Turn raw datasets into actionable business insights using SQL, Excel, Python (Pandas/NumPy), ETL pipelines, and BI visualization tools.",
                    30,
                    5
            )
    );

    public static final List<SkillDef> SKILLS = List.of(
            // CORE_CS (9)
            new SkillDef("dsa", "Data Structures & Algorithms", SkillCategory.CORE_CS,
                    "Arrays, trees, graphs, hashing, greedy, and dynamic programming for problem solving.",
                    60, "Practice daily in PlacementOS DSA Tracker + Adaptive Revisions", true),
            new SkillDef("oop", "Object-Oriented Programming", SkillCategory.CORE_CS,
                    "Encapsulation, inheritance, polymorphism, abstraction, and SOLID design basics.",
                    16, "Implement clean class hierarchies and SOLID refactors", true),
            new SkillDef("dbms", "DBMS", SkillCategory.CORE_CS,
                    "Normalization, indexing, transactions, ACID properties, locking, and query plans.",
                    20, "Study B-Trees, isolation levels, and EXPLAIN plans", true),
            new SkillDef("os", "Operating Systems", SkillCategory.CORE_CS,
                    "Processes, threads, CPU scheduling, synchronization, deadlocks, and virtual memory.",
                    20, "Review scheduling algorithms and paging mechanics", true),
            new SkillDef("cn", "Computer Networks", SkillCategory.CORE_CS,
                    "OSI/TCP-IP layers, HTTP/HTTPS, DNS, TLS, sockets, and REST transport basics.",
                    16, "Trace an HTTPS request lifecycle end-to-end", true),
            new SkillDef("system-design", "System Design", SkillCategory.CORE_CS,
                    "Scalability, load balancing, caching, sharding, queues, and trade-off analysis.",
                    28, "Practice LLD & HLD for common web services", true),
            new SkillDef("multithreading", "Multithreading", SkillCategory.CORE_CS,
                    "Concurrency primitives, thread pools, locks, race conditions, and async execution.",
                    14, "Build producer-consumer and executor pool examples", true),
            new SkillDef("design-patterns", "Design Patterns", SkillCategory.CORE_CS,
                    "Factory, Strategy, Builder, Observer, Adapter, and Singleton patterns in practice.",
                    12, "Refactor conditional logic into Strategy/Factory patterns", true),
            new SkillDef("unit-testing", "Unit Testing", SkillCategory.CORE_CS,
                    "Writing reliable, deterministic unit and integration tests for business logic.",
                    10, "Test edge cases, boundaries, and mocked dependencies", false),

            // LANGUAGE (8)
            new SkillDef("java", "Java", SkillCategory.LANGUAGE,
                    "Core Java 21 syntax, collections, streams, exceptions, generics, and JVM basics.",
                    30, "Build CLI/service modules using Collections and Streams", false),
            new SkillDef("python", "Python", SkillCategory.LANGUAGE,
                    "Clean Python scripting, data structures, comprehensions, virtualenvs, and packages.",
                    22, "Write data-cleaning and automation scripts", false),
            new SkillDef("javascript", "JavaScript", SkillCategory.LANGUAGE,
                    "ES6+, closures, promises, async/await, event loop, DOM manipulation, and fetch.",
                    28, "Master async patterns and DOM event delegation", false),
            new SkillDef("typescript", "TypeScript", SkillCategory.LANGUAGE,
                    "Static typing, interfaces, unions, generics, and type-safe React/Node codebases.",
                    16, "Migrate a JS module to strict TypeScript", false),
            new SkillDef("cpp", "C++", SkillCategory.LANGUAGE,
                    "Modern C++ syntax, STL containers/algorithms, references, and memory management.",
                    24, "Use STL effectively for algorithmic problem solving", false),
            new SkillDef("sql", "SQL", SkillCategory.LANGUAGE,
                    "Joins, CTEs, subqueries, window functions, aggregations, and schema design.",
                    20, "Solve analytics & relational query challenges", false),
            new SkillDef("html", "HTML", SkillCategory.LANGUAGE,
                    "Semantic markup, forms, validation attributes, SEO tags, and accessible landmarks.",
                    10, "Audit forms and navigation with semantic tags", false),
            new SkillDef("css", "CSS", SkillCategory.LANGUAGE,
                    "Box model, Flexbox, Grid, custom properties, transitions, and responsive layouts.",
                    16, "Recreate clean dashboard grids with Flex & Grid", false),

            // BACKEND (10)
            new SkillDef("spring-boot", "Spring Boot", SkillCategory.BACKEND,
                    "Auto-configuration, DI/IoC, layered REST services, profiles, and validation.",
                    26, "Build a CRUD + analytics REST API with layered services", false),
            new SkillDef("spring-security", "Spring Security", SkillCategory.BACKEND,
                    "Filter chains, stateless auth, BCrypt hashing, CORS, and RBAC authorization.",
                    16, "Configure stateless JWT filter chain with method guards", false),
            new SkillDef("spring-data-jpa", "Spring Data JPA", SkillCategory.BACKEND,
                    "Entities, JPQL, fetch strategies, specifications, transactions, and N+1 fixes.",
                    16, "Practice JOIN FETCH, aggregate projections, and locking", false),
            new SkillDef("hibernate", "Hibernate", SkillCategory.BACKEND,
                    "ORM lifecycle, persistence context, dirty checking, caching, and DDL management.",
                    12, "Trace SQL generated by lazy vs. eager associations", false),
            new SkillDef("node-js", "Node.js", SkillCategory.BACKEND,
                    "Non-blocking I/O, modules, streams, env config, and HTTP server fundamentals.",
                    16, "Build lightweight API services with async handlers", false),
            new SkillDef("express-js", "Express.js", SkillCategory.BACKEND,
                    "Routing, middleware pipelines, error handling, validation, and REST structuring.",
                    12, "Create modular Express routers with centralized errors", false),
            new SkillDef("rest-apis", "REST APIs", SkillCategory.BACKEND,
                    "Resource modeling, HTTP methods/status codes, pagination, idempotency, and errors.",
                    12, "Design clean versioned API contracts and DTOs", false),
            new SkillDef("jwt", "JWT", SkillCategory.BACKEND,
                    "Signed tokens, claims, expiration, refresh rotation, and safe client storage.",
                    8, "Implement access/refresh lifecycle with proper expiry", false),
            new SkillDef("kafka", "Kafka", SkillCategory.BACKEND,
                    "Topics, partitions, consumer groups, offsets, and event-driven decoupling.",
                    16, "Build a simple producer-consumer event pipeline", false),
            new SkillDef("microservices", "Microservices", SkillCategory.BACKEND,
                    "Service boundaries, API gateways, resilience patterns, and distributed tracing.",
                    18, "Compare modular monolith vs. distributed trade-offs", false),

            // FRONTEND (6)
            new SkillDef("react", "React", SkillCategory.FRONTEND,
                    "Components, hooks, state lifting, effects, memoization, routing, and forms.",
                    28, "Build multi-page apps with custom hooks and context", false),
            new SkillDef("next-js", "Next.js", SkillCategory.FRONTEND,
                    "App Router, SSR/SSG/ISR rendering strategies, SEO metadata, and data fetching.",
                    18, "Build an SSR/static hybrid web app", false),
            new SkillDef("redux", "Redux", SkillCategory.FRONTEND,
                    "Centralized state, slices, selectors, async thunks, and predictable updates.",
                    10, "Manage complex client state cleanly with RTK", false),
            new SkillDef("tailwind-css", "Tailwind CSS", SkillCategory.FRONTEND,
                    "Utility-first styling, design tokens, dark/light themes, and responsive variants.",
                    10, "Implement consistent design tokens across components", false),
            new SkillDef("vite", "Vite", SkillCategory.FRONTEND,
                    "Fast dev server, ES module bundling, env variables, aliases, and proxy setup.",
                    6, "Configure code-splitting and environment configs", false),
            new SkillDef("responsive-design", "Responsive Design", SkillCategory.FRONTEND,
                    "Mobile-first breakpoints, fluid grids, accessible contrast, and touch-friendly UI.",
                    10, "Verify layouts across 360px, 768px, and 1280px+ screens", false),

            // DATABASE (4)
            new SkillDef("mysql", "MySQL", SkillCategory.DATABASE,
                    "InnoDB indexing, constraints, utf8mb4, migrations, backups, and query tuning.",
                    16, "Write safe ALTER migrations and inspect EXPLAIN output", false),
            new SkillDef("postgresql", "PostgreSQL", SkillCategory.DATABASE,
                    "Advanced SQL, JSONB, CTEs, partial indexes, and transactional DDL.",
                    16, "Compare PostgreSQL indexing and JSONB queries", false),
            new SkillDef("mongodb", "MongoDB", SkillCategory.DATABASE,
                    "Document modeling, embedding vs. referencing, aggregation pipelines, and indexes.",
                    12, "Model read-heavy nested entities with aggregation", false),
            new SkillDef("redis", "Redis", SkillCategory.DATABASE,
                    "In-memory caching, TTLs, data structures, rate limiting, and pub/sub basics.",
                    10, "Add cache-aside caching and rate-limiting keys", false),

            // DEVOPS_TOOLS (11)
            new SkillDef("git", "Git", SkillCategory.DEVOPS_TOOLS,
                    "Branching, rebasing, merge conflicts, pull requests, and clean commit history.",
                    8, "Practice feature-branch PR workflows daily", false),
            new SkillDef("docker", "Docker", SkillCategory.DEVOPS_TOOLS,
                    "Dockerfiles, multi-stage builds, volumes, networking, and Docker Compose.",
                    14, "Containerize a full-stack app with MySQL via Compose", false),
            new SkillDef("kubernetes", "Kubernetes", SkillCategory.DEVOPS_TOOLS,
                    "Pods, Deployments, Services, ConfigMaps, Secrets, and basic scaling concepts.",
                    18, "Deploy a stateless API manifest locally via kind/minikube", false),
            new SkillDef("maven", "Maven", SkillCategory.DEVOPS_TOOLS,
                    "POM lifecycle, dependencies, plugins, profiles, and reproducible Java builds.",
                    6, "Configure build profiles and test execution plugins", false),
            new SkillDef("linux", "Linux", SkillCategory.DEVOPS_TOOLS,
                    "Shell commands, permissions, processes, SSH, networking checks, and log inspection.",
                    12, "Navigate server logs, cron jobs, and file permissions", false),
            new SkillDef("ci-cd", "CI/CD", SkillCategory.DEVOPS_TOOLS,
                    "Automated build, lint, test, and deployment pipelines (e.g., GitHub Actions).",
                    10, "Automate mvn test + npm run build on pull requests", false),
            new SkillDef("aws", "AWS", SkillCategory.DEVOPS_TOOLS,
                    "Core cloud building blocks: IAM, EC2, S3, RDS, CloudWatch, and deployment basics.",
                    20, "Deploy a sample service with RDS and scoped IAM roles", false),
            new SkillDef("postman", "Postman", SkillCategory.DEVOPS_TOOLS,
                    "API collections, environments, auth variables, and automated response assertions.",
                    5, "Maintain reusable collections for every endpoint", false),
            new SkillDef("swagger-openapi", "Swagger / OpenAPI", SkillCategory.DEVOPS_TOOLS,
                    "OpenAPI 3 specs, interactive Swagger docs, and DTO contract documentation.",
                    5, "Annotate REST endpoints and verify generated schemas", false),
            new SkillDef("junit", "JUnit", SkillCategory.DEVOPS_TOOLS,
                    "JUnit 5 assertions, parameterized tests, lifecycle hooks, and Spring test slices.",
                    8, "Write deterministic unit tests for core domain logic", false),
            new SkillDef("mockito", "Mockito", SkillCategory.DEVOPS_TOOLS,
                    "Stubbing, verification, argument captors, and isolating service dependencies.",
                    6, "Test edge/failure paths without external dependencies", false),

            // DATA_ANALYTICS (7)
            new SkillDef("excel", "Excel", SkillCategory.DATA_ANALYTICS,
                    "Formulas, XLOOKUP, pivot tables, conditional formatting, and data cleaning.",
                    14, "Build interactive KPI summary sheets with pivot tables", false),
            new SkillDef("pandas", "Pandas", SkillCategory.DATA_ANALYTICS,
                    "DataFrames, joins, groupby, missing-value handling, and time-series transforms.",
                    18, "Clean and summarize messy CSV datasets end-to-end", false),
            new SkillDef("numpy", "NumPy", SkillCategory.DATA_ANALYTICS,
                    "Vectorized arrays, broadcasting, aggregations, and basic statistical operations.",
                    10, "Replace slow Python loops with vectorized ops", false),
            new SkillDef("power-bi", "Power BI", SkillCategory.DATA_ANALYTICS,
                    "Data modeling, DAX measures, relationships, and executive-ready dashboards.",
                    16, "Build a multi-page sales/operations dashboard", false),
            new SkillDef("tableau", "Tableau", SkillCategory.DATA_ANALYTICS,
                    "Calculated fields, filters, drill-downs, and visual storytelling dashboards.",
                    16, "Publish an interactive portfolio workbook", false),
            new SkillDef("data-analysis", "Data Analysis", SkillCategory.DATA_ANALYTICS,
                    "Exploratory analysis, hypothesis testing, cohort/funnel metrics, and storytelling.",
                    20, "Publish 2–3 end-to-end case studies with clear findings", false),
            new SkillDef("etl", "ETL", SkillCategory.DATA_ANALYTICS,
                    "Data extraction, schema mapping, validation, transformation, and loading workflows.",
                    14, "Build a repeatable raw-to-clean SQL/Python pipeline", false)
    );

    public static final List<PrerequisiteDef> PREREQUISITES = List.of(
            // Core CS & Java Backend DAG
            new PrerequisiteDef("oop", "java"),
            new PrerequisiteDef("multithreading", "java"),
            new PrerequisiteDef("multithreading", "oop"),
            new PrerequisiteDef("design-patterns", "oop"),
            new PrerequisiteDef("junit", "java"),
            new PrerequisiteDef("mockito", "junit"),
            new PrerequisiteDef("unit-testing", "junit"),
            new PrerequisiteDef("maven", "java"),
            new PrerequisiteDef("rest-apis", "cn"),
            new PrerequisiteDef("spring-boot", "java"),
            new PrerequisiteDef("spring-boot", "oop"),
            new PrerequisiteDef("spring-boot", "maven"),
            new PrerequisiteDef("spring-boot", "rest-apis"),
            new PrerequisiteDef("hibernate", "java"),
            new PrerequisiteDef("hibernate", "sql"),
            new PrerequisiteDef("hibernate", "dbms"),
            new PrerequisiteDef("spring-data-jpa", "spring-boot"),
            new PrerequisiteDef("spring-data-jpa", "hibernate"),
            new PrerequisiteDef("spring-security", "spring-boot"),
            new PrerequisiteDef("jwt", "rest-apis"),
            new PrerequisiteDef("swagger-openapi", "rest-apis"),
            new PrerequisiteDef("postman", "rest-apis"),
            new PrerequisiteDef("kafka", "spring-boot"),
            new PrerequisiteDef("microservices", "spring-boot"),
            new PrerequisiteDef("microservices", "docker"),
            new PrerequisiteDef("microservices", "rest-apis"),

            // Databases
            new PrerequisiteDef("dbms", "sql"),
            new PrerequisiteDef("mysql", "sql"),
            new PrerequisiteDef("mysql", "dbms"),
            new PrerequisiteDef("postgresql", "sql"),
            new PrerequisiteDef("postgresql", "dbms"),
            new PrerequisiteDef("mongodb", "rest-apis"),
            new PrerequisiteDef("redis", "dbms"),

            // Frontend & Node DAG
            new PrerequisiteDef("css", "html"),
            new PrerequisiteDef("responsive-design", "css"),
            new PrerequisiteDef("tailwind-css", "css"),
            new PrerequisiteDef("javascript", "html"),
            new PrerequisiteDef("typescript", "javascript"),
            new PrerequisiteDef("react", "javascript"),
            new PrerequisiteDef("react", "html"),
            new PrerequisiteDef("react", "css"),
            new PrerequisiteDef("vite", "javascript"),
            new PrerequisiteDef("redux", "react"),
            new PrerequisiteDef("next-js", "react"),
            new PrerequisiteDef("next-js", "typescript"),
            new PrerequisiteDef("node-js", "javascript"),
            new PrerequisiteDef("express-js", "node-js"),
            new PrerequisiteDef("express-js", "rest-apis"),

            // DevOps & Cloud DAG
            new PrerequisiteDef("docker", "linux"),
            new PrerequisiteDef("docker", "git"),
            new PrerequisiteDef("kubernetes", "docker"),
            new PrerequisiteDef("ci-cd", "git"),
            new PrerequisiteDef("aws", "linux"),
            new PrerequisiteDef("aws", "cn"),

            // System Design DAG
            new PrerequisiteDef("system-design", "dsa"),
            new PrerequisiteDef("system-design", "dbms"),
            new PrerequisiteDef("system-design", "os"),
            new PrerequisiteDef("system-design", "cn"),

            // Data Analytics DAG
            new PrerequisiteDef("numpy", "python"),
            new PrerequisiteDef("pandas", "python"),
            new PrerequisiteDef("pandas", "numpy"),
            new PrerequisiteDef("etl", "sql"),
            new PrerequisiteDef("etl", "python"),
            new PrerequisiteDef("power-bi", "sql"),
            new PrerequisiteDef("power-bi", "excel"),
            new PrerequisiteDef("tableau", "sql"),
            new PrerequisiteDef("data-analysis", "sql"),
            new PrerequisiteDef("data-analysis", "pandas"),
            new PrerequisiteDef("data-analysis", "excel")
    );

    public static final List<RoleRequirementDef> ROLE_REQUIREMENTS = List.of(
            // 1. JAVA_BACKEND
            req("JAVA_BACKEND", "java", 4, 14.0, SkillPriorityTier.CORE, true),
            req("JAVA_BACKEND", "oop", 3, 8.0, SkillPriorityTier.CORE, true),
            req("JAVA_BACKEND", "spring-boot", 4, 14.0, SkillPriorityTier.CORE, true),
            req("JAVA_BACKEND", "spring-data-jpa", 3, 8.0, SkillPriorityTier.CORE, true),
            req("JAVA_BACKEND", "spring-security", 3, 8.0, SkillPriorityTier.CORE, true),
            req("JAVA_BACKEND", "rest-apis", 4, 10.0, SkillPriorityTier.CORE, true),
            req("JAVA_BACKEND", "sql", 3, 8.0, SkillPriorityTier.CORE, true),
            req("JAVA_BACKEND", "mysql", 3, 7.0, SkillPriorityTier.CORE, true),
            req("JAVA_BACKEND", "dbms", 3, 6.0, SkillPriorityTier.CORE, true),
            req("JAVA_BACKEND", "jwt", 3, 5.0, SkillPriorityTier.IMPORTANT, true),
            req("JAVA_BACKEND", "hibernate", 3, 5.0, SkillPriorityTier.IMPORTANT, true),
            req("JAVA_BACKEND", "dsa", 3, 8.0, SkillPriorityTier.CORE, true),
            req("JAVA_BACKEND", "git", 3, 4.0, SkillPriorityTier.IMPORTANT, true),
            req("JAVA_BACKEND", "maven", 3, 3.0, SkillPriorityTier.IMPORTANT, true),
            req("JAVA_BACKEND", "junit", 3, 4.0, SkillPriorityTier.IMPORTANT, true),
            req("JAVA_BACKEND", "mockito", 2, 3.0, SkillPriorityTier.IMPORTANT, false),
            req("JAVA_BACKEND", "docker", 2, 4.0, SkillPriorityTier.IMPORTANT, false),
            req("JAVA_BACKEND", "redis", 2, 3.0, SkillPriorityTier.BONUS, false),
            req("JAVA_BACKEND", "multithreading", 3, 5.0, SkillPriorityTier.IMPORTANT, false),
            req("JAVA_BACKEND", "design-patterns", 2, 3.0, SkillPriorityTier.BONUS, false),
            req("JAVA_BACKEND", "swagger-openapi", 2, 2.0, SkillPriorityTier.BONUS, false),
            req("JAVA_BACKEND", "postman", 3, 2.0, SkillPriorityTier.IMPORTANT, false),
            req("JAVA_BACKEND", "kafka", 2, 3.0, SkillPriorityTier.BONUS, false),
            req("JAVA_BACKEND", "microservices", 2, 3.0, SkillPriorityTier.BONUS, false),

            // 2. FRONTEND
            req("FRONTEND", "html", 4, 10.0, SkillPriorityTier.CORE, true),
            req("FRONTEND", "css", 4, 11.0, SkillPriorityTier.CORE, true),
            req("FRONTEND", "javascript", 4, 15.0, SkillPriorityTier.CORE, true),
            req("FRONTEND", "react", 4, 16.0, SkillPriorityTier.CORE, true),
            req("FRONTEND", "typescript", 3, 10.0, SkillPriorityTier.CORE, true),
            req("FRONTEND", "responsive-design", 3, 8.0, SkillPriorityTier.CORE, true),
            req("FRONTEND", "tailwind-css", 3, 7.0, SkillPriorityTier.IMPORTANT, true),
            req("FRONTEND", "rest-apis", 3, 7.0, SkillPriorityTier.CORE, true),
            req("FRONTEND", "git", 3, 5.0, SkillPriorityTier.CORE, true),
            req("FRONTEND", "vite", 2, 4.0, SkillPriorityTier.IMPORTANT, false),
            req("FRONTEND", "redux", 2, 5.0, SkillPriorityTier.IMPORTANT, false),
            req("FRONTEND", "next-js", 2, 6.0, SkillPriorityTier.BONUS, false),
            req("FRONTEND", "dsa", 2, 5.0, SkillPriorityTier.IMPORTANT, false),
            req("FRONTEND", "cn", 2, 3.0, SkillPriorityTier.IMPORTANT, false),
            req("FRONTEND", "unit-testing", 2, 3.0, SkillPriorityTier.BONUS, false),

            // 3. FULL_STACK
            req("FULL_STACK", "html", 3, 6.0, SkillPriorityTier.CORE, true),
            req("FULL_STACK", "css", 3, 6.0, SkillPriorityTier.CORE, true),
            req("FULL_STACK", "javascript", 4, 11.0, SkillPriorityTier.CORE, true),
            req("FULL_STACK", "typescript", 3, 7.0, SkillPriorityTier.IMPORTANT, false),
            req("FULL_STACK", "react", 3, 12.0, SkillPriorityTier.CORE, true),
            req("FULL_STACK", "tailwind-css", 3, 5.0, SkillPriorityTier.IMPORTANT, false),
            req("FULL_STACK", "java", 3, 8.0, SkillPriorityTier.CORE, true),
            req("FULL_STACK", "spring-boot", 3, 9.0, SkillPriorityTier.CORE, true),
            req("FULL_STACK", "node-js", 2, 5.0, SkillPriorityTier.BONUS, false),
            req("FULL_STACK", "express-js", 2, 4.0, SkillPriorityTier.BONUS, false),
            req("FULL_STACK", "rest-apis", 4, 9.0, SkillPriorityTier.CORE, true),
            req("FULL_STACK", "jwt", 3, 5.0, SkillPriorityTier.IMPORTANT, true),
            req("FULL_STACK", "sql", 3, 8.0, SkillPriorityTier.CORE, true),
            req("FULL_STACK", "mysql", 3, 6.0, SkillPriorityTier.CORE, true),
            req("FULL_STACK", "mongodb", 2, 4.0, SkillPriorityTier.BONUS, false),
            req("FULL_STACK", "dbms", 3, 5.0, SkillPriorityTier.CORE, true),
            req("FULL_STACK", "dsa", 3, 7.0, SkillPriorityTier.CORE, true),
            req("FULL_STACK", "git", 3, 4.0, SkillPriorityTier.CORE, true),
            req("FULL_STACK", "docker", 2, 5.0, SkillPriorityTier.IMPORTANT, false),
            req("FULL_STACK", "ci-cd", 2, 3.0, SkillPriorityTier.BONUS, false),
            req("FULL_STACK", "aws", 2, 3.0, SkillPriorityTier.BONUS, false),

            // 4. SDE
            req("SDE", "dsa", 4, 24.0, SkillPriorityTier.CORE, true),
            req("SDE", "oop", 4, 10.0, SkillPriorityTier.CORE, true),
            req("SDE", "java", 3, 10.0, SkillPriorityTier.CORE, true),
            req("SDE", "cpp", 2, 5.0, SkillPriorityTier.BONUS, false),
            req("SDE", "dbms", 3, 9.0, SkillPriorityTier.CORE, true),
            req("SDE", "sql", 3, 7.0, SkillPriorityTier.CORE, true),
            req("SDE", "os", 3, 9.0, SkillPriorityTier.CORE, true),
            req("SDE", "cn", 3, 8.0, SkillPriorityTier.CORE, true),
            req("SDE", "system-design", 3, 10.0, SkillPriorityTier.IMPORTANT, true),
            req("SDE", "multithreading", 3, 5.0, SkillPriorityTier.IMPORTANT, false),
            req("SDE", "design-patterns", 2, 4.0, SkillPriorityTier.IMPORTANT, false),
            req("SDE", "rest-apis", 3, 5.0, SkillPriorityTier.IMPORTANT, true),
            req("SDE", "git", 3, 4.0, SkillPriorityTier.CORE, true),
            req("SDE", "linux", 2, 3.0, SkillPriorityTier.IMPORTANT, false),
            req("SDE", "unit-testing", 2, 3.0, SkillPriorityTier.BONUS, false),
            req("SDE", "docker", 2, 2.0, SkillPriorityTier.BONUS, false),

            // 5. DATA_ANALYST
            req("DATA_ANALYST", "sql", 4, 20.0, SkillPriorityTier.CORE, true),
            req("DATA_ANALYST", "excel", 4, 14.0, SkillPriorityTier.CORE, true),
            req("DATA_ANALYST", "python", 3, 12.0, SkillPriorityTier.CORE, true),
            req("DATA_ANALYST", "pandas", 3, 12.0, SkillPriorityTier.CORE, true),
            req("DATA_ANALYST", "numpy", 2, 6.0, SkillPriorityTier.IMPORTANT, true),
            req("DATA_ANALYST", "data-analysis", 4, 16.0, SkillPriorityTier.CORE, true),
            req("DATA_ANALYST", "power-bi", 3, 10.0, SkillPriorityTier.CORE, true),
            req("DATA_ANALYST", "tableau", 2, 6.0, SkillPriorityTier.BONUS, false),
            req("DATA_ANALYST", "etl", 2, 6.0, SkillPriorityTier.IMPORTANT, false),
            req("DATA_ANALYST", "dbms", 2, 5.0, SkillPriorityTier.IMPORTANT, true),
            req("DATA_ANALYST", "postgresql", 2, 4.0, SkillPriorityTier.BONUS, false),
            req("DATA_ANALYST", "mysql", 2, 4.0, SkillPriorityTier.IMPORTANT, false),
            req("DATA_ANALYST", "git", 2, 3.0, SkillPriorityTier.IMPORTANT, false)
    );

    private static RoleRequirementDef req(
            String roleCode,
            String skillSlug,
            int requiredLevel,
            double weight,
            SkillPriorityTier priorityTier,
            boolean required
    ) {
        return new RoleRequirementDef(roleCode, skillSlug, requiredLevel, weight, priorityTier, required);
    }

    /**
     * Validates catalogue referential integrity and guarantees the prerequisite graph is a DAG.
     * Throws {@link IllegalStateException} on any duplicate, dangling reference, self-loop, or cycle.
     */
    public static void validateCatalogue() {
        Set<String> roleCodes = new HashSet<>();
        for (RoleDef role : ROLES) {
            if (!roleCodes.add(role.code())) {
                throw new IllegalStateException("Duplicate career role code: " + role.code());
            }
            if (role.dsaTargetPoints() <= 0) {
                throw new IllegalStateException("Invalid dsaTargetPoints for role: " + role.code());
            }
        }

        Set<String> skillSlugs = new HashSet<>();
        Set<String> skillNames = new HashSet<>();
        for (SkillDef skill : SKILLS) {
            if (!skillSlugs.add(skill.slug())) {
                throw new IllegalStateException("Duplicate skill slug: " + skill.slug());
            }
            if (!skillNames.add(skill.name())) {
                throw new IllegalStateException("Duplicate skill name: " + skill.name());
            }
            if (skill.estimatedHours() <= 0) {
                throw new IllegalStateException("Invalid estimatedHours for skill: " + skill.slug());
            }
        }

        Map<String, List<String>> adjacency = new HashMap<>();
        Map<String, Integer> inDegree = new HashMap<>();
        for (String slug : skillSlugs) {
            adjacency.put(slug, new ArrayList<>());
            inDegree.put(slug, 0);
        }

        Set<String> edgeKeys = new HashSet<>();
        for (PrerequisiteDef edge : PREREQUISITES) {
            if (!skillSlugs.contains(edge.skillSlug())) {
                throw new IllegalStateException("Unknown skill slug in prerequisite edge: " + edge.skillSlug());
            }
            if (!skillSlugs.contains(edge.prerequisiteSlug())) {
                throw new IllegalStateException("Unknown prerequisite slug: " + edge.prerequisiteSlug());
            }
            if (edge.skillSlug().equals(edge.prerequisiteSlug())) {
                throw new IllegalStateException("Self-loop prerequisite on skill: " + edge.skillSlug());
            }
            String key = edge.skillSlug() + "<-" + edge.prerequisiteSlug();
            if (!edgeKeys.add(key)) {
                throw new IllegalStateException("Duplicate prerequisite edge: " + key);
            }
            // Edge direction for topo sort: prerequisite -> dependent skill
            adjacency.get(edge.prerequisiteSlug()).add(edge.skillSlug());
            inDegree.put(edge.skillSlug(), inDegree.get(edge.skillSlug()) + 1);
        }

        Deque<String> queue = new ArrayDeque<>();
        for (Map.Entry<String, Integer> entry : inDegree.entrySet()) {
            if (entry.getValue() == 0) {
                queue.add(entry.getKey());
            }
        }

        int visited = 0;
        while (!queue.isEmpty()) {
            String node = queue.poll();
            visited++;
            for (String next : adjacency.get(node)) {
                int updated = inDegree.get(next) - 1;
                inDegree.put(next, updated);
                if (updated == 0) {
                    queue.add(next);
                }
            }
        }

        if (visited != skillSlugs.size()) {
            throw new IllegalStateException(
                    "Cycle detected in skill prerequisite graph (visited " + visited + " of " + skillSlugs.size() + " skills)"
            );
        }

        Set<String> reqKeys = new HashSet<>();
        for (RoleRequirementDef r : ROLE_REQUIREMENTS) {
            if (!roleCodes.contains(r.roleCode())) {
                throw new IllegalStateException("Unknown role code in requirement: " + r.roleCode());
            }
            if (!skillSlugs.contains(r.skillSlug())) {
                throw new IllegalStateException("Unknown skill slug in requirement: " + r.skillSlug());
            }
            if (r.requiredLevel() < 1 || r.requiredLevel() > 4) {
                throw new IllegalStateException("requiredLevel out of range (1–4) for " + r.roleCode() + ":" + r.skillSlug());
            }
            if (r.weight() <= 0.0) {
                throw new IllegalStateException("weight must be positive for " + r.roleCode() + ":" + r.skillSlug());
            }
            String key = r.roleCode() + ":" + r.skillSlug();
            if (!reqKeys.add(key)) {
                throw new IllegalStateException("Duplicate role requirement: " + key);
            }
        }
    }
}
