# Devin Prompt: Migrate Enhanced Pet Clinic to Spring Boot 3.2 / Java 17

> Paste this entire document into a new Devin session as the initial prompt.
> Devin should treat each numbered phase as a separate commit and verify the
> project compiles before moving to the next phase.

---

## 1. Context & Goal

**Repository:** `mmac-code/enhanced-pet-clinic`
**Branch:** create a new branch `devin/spring-boot-3-migration` off `master`.

**Goal:** Migrate the Enhanced Pet Clinic application from
**Spring Boot 1.3.3.RELEASE / Java 8** to **Spring Boot 3.2.x / Java 17+**.

This is a multi-phase migration. Work through each phase sequentially. After
every phase, the project **must compile** (`mvn clean compile`) and tests must
either pass or fail with errors that are clearly attributable to a later
phase. Do not skip ahead. Open one PR at the end with all phases as separate
commits.

### Stepping-stone strategy

Do not jump from Boot 1.3 → 3.2 in one bound. Use an intermediate stop at
**Spring Boot 2.7.x** (still on `javax.*`), get the app compiling and running
there, then bump to **3.2.x** (`jakarta.*`). Each step has its own commit.

### Constraints / guardrails

- Do **not** change business logic or database schema structure.
- Preserve all existing functionality (Atom feed, remember-me, Web Flow user
  creation, profile-based security, exports).
- Keep all three Spring profiles working: `dev` (HSQLDB in-memory), `test`
  (MySQL), `live` (MySQL + HTTPS).
- If a dependency has no Jakarta-compatible replacement, **stop and report**
  rather than silently removing functionality.
- Never `--no-verify` commits, never force-push `master`, never edit
  generated files by hand.

---

## 2. Phased Plan (one commit per phase)

### Phase 0 — Baseline check (no code changes)

1. `mvn -v` and confirm Java 17 is on `JAVA_HOME` (install Temurin 17 if not).
2. `mvn -DskipTests clean compile` against the current `master` so we have a
   known starting point in the build log.
3. Run `mvn test` and capture the baseline test result.

If the baseline does not compile on the existing JDK, ping the user before
proceeding.

---

### Phase 1 — Preparatory cleanup (commit: `chore: prep for boot upgrade`)

These changes are still valid on Boot 1.3 and reduce noise in later diffs.

- `src/main/java/sample/ui/SampleWebUiApplication.java` (lines 18–29):
  Replace the trio
  ```java
  @ComponentScan
  @Configuration
  @EnableAutoConfiguration
  ```
  with a single `@SpringBootApplication`. Keep `@EnableConfigurationProperties`.
- Anywhere `<scope>provided</scope>` is used purely for Lombok, leave it
  alone. Do **not** introduce `lombok-maven-plugin` yet.

Verify: `mvn clean compile` passes.

---

### Phase 2 — Bump to Spring Boot 2.7.x (commit: `build: upgrade to spring boot 2.7`)

This is the intermediate landing pad. Stay on `javax.*`.

**`pom.xml`:**

- Line 14: `<version>1.3.3.RELEASE</version>` → `<version>2.7.18</version>`.
- Line 25: `<java.version>1.8</java.version>` → `<java.version>17</java.version>`.
- Line 28: `<webflow-version>2.4.0.RELEASE</webflow-version>` →
  `<webflow-version>2.7.0</webflow-version>`.
- Lines 73–76 (`spring-boot-starter-remote-shell`): **delete this dependency**
  (removed in Boot 2.x; the README's "Remote Shell" feature must be removed
  from the README in Phase 7).
- Lines 95–97: `thymeleaf-extras-springsecurity4` →
  `thymeleaf-extras-springsecurity5`.
- Lines 128–131: replace
  ```xml
  <groupId>mysql</groupId>
  <artifactId>mysql-connector-java</artifactId>
  ```
  with
  ```xml
  <groupId>com.mysql</groupId>
  <artifactId>mysql-connector-j</artifactId>
  ```
- Lines 160–185: **delete every `com.github.dandelion` dependency**
  (`datatables-thymeleaf`, `datatables-export-itext`, `datatables-export-poi`,
  `datatables-export-poi-ooxml`, `dandelion-ehcache`).
- Line 219: `<version>1.16.8</version>` → `<version>1.18.30</version>` for
  Lombok.
- Lines 229–235 inside `spring-boot-maven-plugin`: remove the entire nested
  `<dependencies>` block (the `springloaded` artifact is gone in Boot 2+).
- Drop `<classifier>exec</classifier>` (line 237) — it is no longer required;
  if you leave it, also leave its consumers untouched.
- Add the EhCache 3 + JSR-107 dependency pair (replacing the old
  `net.sf.ehcache:ehcache` block, lines 110–120):
  ```xml
  <dependency>
      <groupId>javax.cache</groupId>
      <artifactId>cache-api</artifactId>
  </dependency>
  <dependency>
      <groupId>org.ehcache</groupId>
      <artifactId>ehcache</artifactId>
  </dependency>
  ```
  *(Boot 2.7 manages the version.)*

**`src/main/java/sample/ui/SampleWebUiApplication.java`:**

- Replace the import
  `org.springframework.boot.actuate.system.ApplicationPidFileWriter` with
  `org.springframework.boot.context.ApplicationPidFileWriter`.
- Replace
  `org.springframework.boot.actuate.system.EmbeddedServerPortFileWriter` with
  `org.springframework.boot.web.context.WebServerPortFileWriter`, and update
  the constructor call inside `main()` accordingly.

**`src/main/java/sample/ui/config/WebMvcConfig.java`:**

- Line 19:
  `org.springframework.boot.context.embedded.FilterRegistrationBean` →
  `org.springframework.boot.web.servlet.FilterRegistrationBean`.
- Line 28: change `extends WebMvcConfigurerAdapter` →
  `implements WebMvcConfigurer` (and update import to
  `org.springframework.web.servlet.config.annotation.WebMvcConfigurer`).
- Lines 31–33: replace `org.thymeleaf.spring4.*` with `org.thymeleaf.spring5.*`
  (still on Boot 2.7).
- Line 61: `configurer.favorPathExtension(true).favorParameter(true);` —
  `favorPathExtension` is deprecated. For Boot 2.7 leave a TODO comment;
  Phase 5 will rip it out for Boot 3.

**`src/main/java/sample/ui/config/MultiHttpSecurityConfig.java`:**

- Line 24:
  `org.springframework.boot.context.embedded.ServletListenerRegistrationBean`
  → `org.springframework.boot.web.servlet.ServletListenerRegistrationBean`.
- `WebSecurityConfigurerAdapter` is **deprecated** in Spring Security 5.7+
  but still works in Boot 2.7. Leave it for now; Phase 5 will refactor it.
- Replace deprecated `auth.jdbcAuthentication()` chained on
  `AuthenticationManagerBuilder` only if a deprecation warning blocks the
  build. Otherwise leave.

**`src/main/java/sample/ui/config/DandelionConfig.java`:** **delete the entire
file**.

**`src/main/resources/templates/`:** Dandelion attributes still parse fine in
Boot 2.7 because the dialect just won't be registered. The pages will render
without the enhanced tables — that is acceptable until Phase 4.

**`src/main/resources/application-live.properties` (line 9) and
`application-test.properties` (line 3):** change
`spring.datasource.driverClassName=com.mysql.jdbc.Driver` to
`spring.datasource.driverClassName=com.mysql.cj.jdbc.Driver`.

**`src/test/java/sample/ui/SampleWebUiApplicationTests.java` & `BaseTests.java`:**
- Replace JUnit 4 imports / `@RunWith(SpringJUnit4ClassRunner.class)` /
  `@SpringApplicationConfiguration` / `@IntegrationTest("server.port:0")`
  with Boot 2.x equivalents:
  ```java
  @SpringBootTest(
      classes = SampleWebUiApplication.class,
      webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
  ```
  and switch to JUnit 5 (`@Test` from `org.junit.jupiter.api`,
  `@AfterEach` instead of `@After`, `Assertions.assertEquals(...)`).

Verify: `mvn clean compile` passes, then `mvn test` — record any failures so
the user knows what was already broken before Phase 3.

---

### Phase 3 — Bump to Spring Boot 3.2.x (commit: `build: upgrade to spring boot 3.2 and jakarta`)

**`pom.xml`:**
- Parent version: `2.7.18` → `3.2.5` (or latest 3.2.x).
- `<webflow-version>2.7.0</webflow-version>` → `<webflow-version>3.0.0</webflow-version>`.
- `thymeleaf-extras-springsecurity5` → `thymeleaf-extras-springsecurity6`.
- Add explicit `<dependency><groupId>jakarta.persistence</groupId>
  <artifactId>jakarta.persistence-api</artifactId></dependency>` only if Maven
  resolution shows it is **not** pulled in transitively by
  `spring-boot-starter-data-jpa`.

**Global `javax → jakarta` rename** (perform with a single ripgrep pass, then
verify each file):

| Old import prefix | New import prefix |
| --- | --- |
| `javax.persistence.` | `jakarta.persistence.` |
| `javax.validation.` | `jakarta.validation.` |
| `javax.servlet.` | `jakarta.servlet.` |
| `javax.annotation.PostConstruct` / `PreDestroy` | `jakarta.annotation.*` |

Files known to require this rename (verify the list with `rg "javax\." src/main/java`):

```
src/main/java/sample/ui/model/Authority.java
src/main/java/sample/ui/model/BaseEntity.java
src/main/java/sample/ui/model/Message.java
src/main/java/sample/ui/model/NamedEntity.java
src/main/java/sample/ui/model/Owner.java
src/main/java/sample/ui/model/PersistentLogin.java
src/main/java/sample/ui/model/Person.java
src/main/java/sample/ui/model/Pet.java
src/main/java/sample/ui/model/PetType.java
src/main/java/sample/ui/model/Specialty.java
src/main/java/sample/ui/model/User.java
src/main/java/sample/ui/model/UserProfile.java
src/main/java/sample/ui/model/Vet.java
src/main/java/sample/ui/model/Visit.java
src/main/java/sample/ui/web/GeneralController.java
src/main/java/sample/ui/web/MessageController.java
src/main/java/sample/ui/web/OwnerController.java
src/main/java/sample/ui/web/PetController.java
src/main/java/sample/ui/web/VisitController.java
src/main/java/sample/ui/view/VetsAtomView.java
src/main/java/sample/ui/flow/UsersFlowHandler.java
src/main/java/sample/ui/config/MultiHttpSecurityConfig.java
```

Replace `org.hibernate.validator.constraints.NotEmpty` with
`jakarta.validation.constraints.NotEmpty` (see `Owner.java` line 31).

**Thymeleaf:** `org.thymeleaf.spring5.*` → `org.thymeleaf.spring6.*` in
`WebMvcConfig.java`.

**`WebMvcConfig.java`:** delete the
`configurer.favorPathExtension(true).favorParameter(true);` call — the API
no longer exists. Replace with the supported alternative if path-extension
content negotiation is actually required (it probably is not for this app).

Verify: `mvn clean compile` should pass except for the security and
properties-related errors handled in Phases 4–5.

---

### Phase 4 — Spring Security refactor (commit: `refactor(security): SecurityFilterChain + requestMatchers`)

Target file: `src/main/java/sample/ui/config/MultiHttpSecurityConfig.java`.

1. Remove all `extends WebSecurityConfigurerAdapter` (classes
   `LiveWebSecurityConfigurerAdapter` lines 151–217 and
   `NonLiveWebSecurityConfigurerAdapter` lines 219–285).
2. Convert each `configure(HttpSecurity http)` method into a
   `@Bean SecurityFilterChain` method. Pattern:
   ```java
   @Bean
   @Order(1)
   @Profile("live")
   public SecurityFilterChain liveSecurityFilterChain(HttpSecurity http) throws Exception {
       http
           .headers(h -> h.frameOptions(f -> f.sameOrigin()))
           .authorizeHttpRequests(a -> a
               .requestMatchers(UNAUTHORIZED_RESOURCE_LIST).permitAll()
               .requestMatchers("/git", "/manage", "/manage/**").hasRole("ADMIN")
               .anyRequest().authenticated())
           .formLogin(f -> f.loginPage("/login").permitAll())
           .rememberMe(rm -> rm
               .useSecureCookie(true)
               .tokenValiditySeconds(60 * 60 * 24 * 10)
               .rememberMeServices(rememberMeServices)
               .key(rememberMeToken))
           .logout(l -> l
               .logoutRequestMatcher(new AntPathRequestMatcher("/logout"))
               .logoutSuccessUrl("/?logout"))
           .sessionManagement(s -> s.maximumSessions(1).expiredUrl("/login?expired"))
           .exceptionHandling(e -> e.accessDeniedPage("/access?error"));
       return http.build();
   }
   ```
3. Convert `configure(WebSecurity web)` into a
   `@Bean WebSecurityCustomizer`:
   ```java
   @Bean
   public WebSecurityCustomizer webSecurityCustomizer() {
       return web -> web.ignoring().requestMatchers(UNSECURED_RESOURCE_LIST);
   }
   ```
4. Replace **every** `antMatchers(...)` with `requestMatchers(...)`.
5. The inner class `ExternalAuthenticationSecurity` extends
   `GlobalAuthenticationConfigurerAdapter`. Convert to a component-style
   bean: drop the adapter, expose a `@Bean UserDetailsService` (the existing
   `JdbcUserDetailsManager` config) and a `@Bean AuthenticationManager`
   built via `HttpSecurity.getSharedObject(AuthenticationManagerBuilder.class)`
   inside the `SecurityFilterChain`, or simpler, expose an
   `AuthenticationProvider` `@Bean` that wires `JdbcUserDetailsManager` +
   `BCryptPasswordEncoder`.
6. Keep the two profile-scoped configs (`live` vs `dev,test`) as separate
   `@Bean` methods with distinct `@Order` values.
7. The inner `RememberMeServices` configurations stay as-is — they only
   needed import path updates.

Verify: `mvn clean compile` passes.

---

### Phase 5 — Properties + remaining config cleanup (commit: `chore: boot 3 properties + dandelion removal`)

**`src/main/resources/application.properties`** — make these exact edits:

| Line(s) | Old | New |
| --- | --- | --- |
| 29 | `server.session-timeout=6000` | `server.servlet.session.timeout=6000s` |
| 30 | `server.tomcat.access_log_enabled=true` | `server.tomcat.accesslog.enabled=true` |
| 41 | `security.user.password=changeme` | **delete** (handle via `InMemoryUserDetailsManager` bean if dev login is still needed) |
| 43 | `security.require-ssl=true` | **delete** (replace with `http.requiresChannel(...)` in the live `SecurityFilterChain`) |
| 44 | `security.enable-csrf=true` | **delete** (CSRF is on by default in Spring Security 6) |
| 45 | `security.basic.enabled=false` | **delete** |
| 59 | `management.contextPath=/manage` | `management.endpoints.web.base-path=/manage` |
| 60 | `management.security.role=SUPERUSER` | **delete** (handled programmatically in `MultiHttpSecurityConfig`) |
| 63–64 | `shell.auth.simple.user.*` | **delete** (remote shell removed) |

**`src/main/resources/application-live.properties` (line 13):**
`spring.datasource.initialize=false` → `spring.sql.init.mode=never`.

**`src/main/resources/application-test.properties` (line 7):**
`spring.datasource.initialize=false` → `spring.sql.init.mode=never`.
Verify the existing `spring.jpa.hibernate.ddl-auto=create-drop` is the
desired behavior (it was, in the original).

**Update README.md:** strip the "Spring Boot Remote Shell" section
(lines 33–39) — the feature is gone in Boot 2+.

Verify: `mvn clean compile` passes; `mvn spring-boot:run` starts on the
`dev` profile and the home page returns HTTP 200.

---

### Phase 6 — Dandelion removal + template rewrite (commit: `feat(ui): replace dandelion with plain DataTables.js`)

Strategy: replace Dandelion with **DataTables.js** loaded directly (the
`org.webjars:datatables` artifact is already on the classpath, line 156 of
the original POM). Use plain Thymeleaf iteration to render the rows.

For each template under `src/main/resources/templates/`:

1. Drop the namespace declarations `xmlns:ddl="..."` and `xmlns:dt="..."` and
   any `ddl:bundle-includes="..."` attributes (e.g. `vetList.html` lines 3–5,
   `ownersList.html` lines 3–5).
2. Strip every `dt:*` and `ddl:*` attribute from `<table>`, `<thead>`,
   `<tbody>`, `<tr>`, `<td>`, and `<div>` elements.
3. For tables that previously had `dt:table="true"` (e.g. `vetsTable`,
   `owners`, message tables), keep the plain HTML `<table id="...">` and add
   a small initialization script in the page footer:
   ```html
   <script th:inline="javascript">
       /*<![CDATA[*/
       $(function () { $('#owners').DataTable({ paging: true, dom: 'lfrtip' }); });
       /*]]>*/
   </script>
   ```
4. The custom export dropdown in `ownersList.html` (lines 22–28 and 55–65) —
   keep the dropdown UI and wire each `<a>` to the existing CSV export
   controller (`sample.ui.config.export.CsvExport`). For `pdf`/`xls`/`xlsx`/`xml`
   formats that previously used the Dandelion exporters, ask the user whether
   to drop them or implement equivalents (e.g. via Apache POI for
   xls/xlsx). Do **not** silently delete these features — flag them in the
   PR description.
5. Delete `src/main/resources/dandelion/dandelion.properties` and
   `src/main/resources/dandelion/datatables/datatables.properties`. Remove
   the empty `dandelion/` directory.
6. Drop the `dandelion` URL pattern from `UNSECURED_RESOURCE_LIST` (line 62
   of `MultiHttpSecurityConfig.java`).

Verify: `mvn clean compile` passes; `mvn spring-boot:run` and manually visit
`/owners.html`, `/vets/list.html`, and `/messages` to confirm the tables
render with DataTables.js client-side.

---

### Phase 7 — EhCache 3, Web Flow, schema, and final polish (commit: `chore: ehcache3 + webflow3 + final fixes`)

**EhCache:** convert `src/main/resources/cache/ehcache.xml` from EhCache 2.x
to **EhCache 3** XML (`http://www.ehcache.org/v3` namespace). The `vets`
cache must stay; the `dandelionCache` cache can be deleted. Add
`spring.cache.jcache.config=classpath:cache/ehcache.xml` to
`application.properties` if `@EnableCaching` / `CacheManager` was previously
auto-wired.

If the rewrite is more work than the user wants, **ask** whether to switch to
Caffeine instead (one dependency swap, no XML).

**Web Flow 3:** open
`src/main/java/sample/ui/config/WebFlowConfig.java`. Spring Web Flow 3.0
keeps the `AbstractFlowConfiguration` API but requires Java 17 and Spring
Framework 6. The bean wiring should still compile; verify nothing else.
`src/main/resources/templates/users/createUser-flow.xml` schema reference
(line 5–6) — leave the 2.0 schema URL; it remains backwards-compatible in
Web Flow 3.

**Schema/SQL files:**
- `src/main/resources/schema-mysql.sql`: backticks and `BOOLEAN`/`TIMESTAMP`
  syntax are still valid in MySQL 8 + Connector/J 8. No edits expected;
  confirm with `mysql -V` against an actual instance.
- `src/main/resources/import.sql`: no schema-affecting changes; leave as-is.
- For HSQLDB, Boot 3 ships HSQLDB 2.7+. Run the app on the `dev` profile
  and watch for any `ON UPDATE CURRENT_TIMESTAMP` style errors —
  HSQLDB syntax differs from MySQL. The original repo already uses
  per-platform `schema-mysql.sql`, so HSQLDB relies on JPA auto-DDL; this
  should still work.

**Tests:** make sure the migrated JUnit 5 tests in
`src/test/java/sample/ui/` actually pass:
```
mvn -Dspring.profiles.active=dev test
```

Final verification checklist (all must pass before opening PR):
- [ ] `mvn clean compile` — green.
- [ ] `mvn -Dspring.profiles.active=dev test` — all tests pass.
- [ ] `mvn -Dspring.profiles.active=dev spring-boot:run` boots; `curl -i
      http://localhost:8080/login` returns 200 and a CSRF token.
- [ ] Manually log in as `user`/`user` and visit `/vets/list.html`,
      `/owners.html`, `/users` (create-user flow). Capture screenshots
      for the PR description.

---

## 3. Verification cadence

After **every** phase commit:

```
mvn -DskipTests clean compile
```

After Phase 4 onward, also run:

```
mvn -Dspring.profiles.active=dev test
```

If a phase introduces a compile error you cannot resolve in ≤ 30 minutes,
**stop and report** with the full Maven output rather than guessing. Do not
collapse phases together to "fix it later".

---

## 4. Deliverables

- One PR titled `Migrate Enhanced Pet Clinic to Spring Boot 3.2 / Java 17`,
  targeting `master` from `devin/spring-boot-3-migration`.
- Commits exactly as enumerated above (one per phase).
- PR description must list:
  - Phases completed.
  - Any features dropped or stubbed (e.g. PDF/XLSX exports if not
    re-implemented).
  - Manual test results (login + each main page) with screenshots.
  - Java + Maven versions used.
- README.md updated to reflect Boot 3 / Java 17 / no remote shell.

---

## 5. Things to escalate to the user (don't guess)

1. EhCache 3 vs Caffeine — confirm preference before rewriting the XML.
2. PDF / XLSX / XLSX / XML export buttons on the Owners page — re-implement
   with Apache POI / iText, or drop?
3. If `mvn spring-boot:run` fails on the `live` profile because of MySQL
   credentials, ask before stubbing.
4. If the Web Flow 3 `users/createUser-flow.xml` regresses the create-user
   integration test, ask whether to rip Web Flow out entirely (simpler) or
   debug it.
