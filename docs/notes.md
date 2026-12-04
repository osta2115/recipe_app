# Notatki – czego się nauczyłem

Notatki do nauki: jak coś działa, pułapki, na które trafiłem, i dlaczego zrobiliśmy coś tak, a nie inaczej. Decyzje projektowe są w `plan.md`, tutaj jest „wiedza ogólna”.

## Spis treści

- [Spring Boot + Docker Compose](#spring-boot--docker-compose)
- [Maven: wersje zależności i BOM](#maven-wersje-zależności-i-bom)
- [Testcontainers](#testcontainers)
- [Walidacja: DTO, encja i baza](#walidacja-dto-encja-i-baza)
- [Czas: `Instant`, `LocalDateTime`, `LocalDate`](#czas-instant-localdatetime-localdate)
- [Spring Security: konfiguracja](#spring-security-konfiguracja)
- [CSRF](#csrf)
- [Sesja i cookie: `/me`, `HttpOnly`, `Secure`, `SameSite`](#sesja-i-cookie-me-httponly-secure-samesite)
- [Logowanie przez własny endpoint JSON](#logowanie-przez-własny-endpoint-json)
- [Wylogowanie (`LogoutFilter`)](#wylogowanie-logoutfilter)
- [Obsługa błędów: `ProblemDetail`](#obsługa-błędów-problemdetail)
- [Konfiguracja: `@ConfigurationProperties` i zmienne środowiskowe](#konfiguracja-configurationproperties-i-zmienne-środowiskowe)
- [Testy: slice'y i repozytoria](#testy-slicey-i-repozytoria)

---

## Spring Boot + Docker Compose

*(2026-12-02, zadanie 0.3a)*

**Jak działa `spring-boot-docker-compose`:**

1. Przy starcie aplikacji szuka `compose.yaml` w katalogu roboczym.
2. Robi `docker compose up` i czeka, aż kontener przyjmuje połączenia (healthcheck niepotrzebny).
3. Rozpoznaje serwis po **nazwie obrazu** (`postgres` → PostgreSQL), czyta zmienne `POSTGRES_USER/PASSWORD/DB` i zmapowany port.
4. Tworzy bean `JdbcConnectionDetails` → nie trzeba `spring.datasource.*` w `application.yml`.
5. Przy zamknięciu aplikacji robi `stop` (nie `down`) – kontener i dane zostają.

**`ConnectionDetails` ma pierwszeństwo przed `spring.datasource.*`** – nawet jak w yml są wpisane dane połączenia, wygrywa compose (i analogicznie `@ServiceConnection` w testach).

**W testach moduł jest domyślnie wyłączony** (`spring.docker.compose.skip.in-tests=true`) – testy biorą bazę z Testcontainers.

**Zależność jako `<optional>true</optional>`** – nie trafia do spakowanego jara, więc działa tylko w dev.

**Port:** `'5432'` (sam port kontenera) → losowy port na hoście, Spring i tak go odczyta. `'15432:5432'` → stały adres dla IDE i brak konfliktu z lokalnym Postgresem.

**Port bez adresu = otwarty na całą sieć.** `'15432:5432'` to skrót od `0.0.0.0:15432:5432`, czyli nasłuchiwanie na wszystkich interfejsach, także na Wi-Fi. Każdy w tej samej sieci (kawiarnia, hotel, firma) może się połączyć z bazą, a hasło dev jest jawne w repo. Pełny format to `adres_hosta:port_hosta:port_kontenera`, a `127.0.0.1:15432:5432` ogranicza dostęp do własnego komputera.

- **Linux:** Docker dopisuje własne reguły iptables, które omijają `ufw`. Firewall „włączony”, a port i tak otwarty.
- **Produkcja:** baza nie publikuje portu na hosta w ogóle. Backend łączy się z nią po nazwie serwisu przez wewnętrzną sieć Dockera.
- Testcontainers tego nie dotyczy, bo mapuje porty po swojemu, na losowy port.

**PostgreSQL 18 – inna ścieżka wolumenu:** od obrazu `postgres:18` montuje się `/var/lib/postgresql`, a nie `/var/lib/postgresql/data` (jak w starszych wersjach i większości tutoriali).

**Klucz `version:` w compose jest przestarzały** – nie wpisywać.

**Aplikacja startuje i od razu się zamyka?** Bez startera web (Tomcata) nic nie trzyma JVM przy życiu – `main` się kończy, Spring zamyka kontekst. To nie błąd.

---

## Maven: wersje zależności i BOM

*(2026-12-02)*

**Zasada: zależnościom zarządzanym przez Spring Boot nie podaje się wersji.** BOM (Bill of Materials) w `spring-boot-starter-parent` dobiera zgodne wersje. Wersję podaje się tylko bibliotekom spoza BOM-u.

**Pułapka, na którą trafiłem:** ręcznie wpisałem `flyway-database-postgresql` 13.13.0, a Boot dociągnął `flyway-core` 12.11.0. Efekt przy starcie:

```
An attempt was made to call a method that does not exist...
PostgreSQLConnection.updateOriginalState()
```

Objaw „metoda nie istnieje” / `NoSuchMethodError` = prawie zawsze **dwie niezgodne wersje bibliotek na classpath**.

**Jak sprawdzić wersje:**

```bash
./mvnw -q dependency:tree -Dincludes=org.flywaydb
```

**Scope `runtime` dla sterownika JDBC** – kod nie powinien kompilować się przeciwko klasom sterownika, potrzebne są dopiero w czasie działania.

---

## Testcontainers

*(2026-12-02)*

**`@ServiceConnection`** – Spring odczytuje z kontenera URL/user/hasło i tworzy `ConnectionDetails` (ten sam mechanizm co docker-compose). W testach zero `spring.datasource.*`.

**Testcontainers 2.x – zmiany nazw:**

- artefakt `org.testcontainers:testcontainers-postgresql` (dawniej `postgresql`),
- klasa `org.testcontainers.postgresql.PostgreSQLContainer` bez generyka; stara `org.testcontainers.containers.PostgreSQLContainer<?>` jest deprecated (IntelliJ potrafi ją podpowiedzieć przy auto-imporcie).

**Kontener jako zwykły `@Bean` = jeden kontener na kontekst Springa, nie na JVM.**
Spring cache'uje konteksty testowe po konfiguracji: `@SpringBootTest`, `@DataJpaTest`, test z innym `@MockitoBean` / profilem → osobne konteksty → osobne kontenery. Konteksty z cache'u żyją do końca JVM, więc kontenery działają równolegle.

**Pułapka z `@Testcontainers` + `@Container static` (JUnit):**
rozszerzenie JUnita startuje i zatrzymuje kontener **per klasa testowa**, nawet gdy pole jest w abstrakcyjnej klasie bazowej. Druga klasa dostaje nowy kontener na innym porcie, a Spring bierze z cache'u kontekst wskazujący na stary port → błędy połączenia.

**Singleton container – pierwsza wersja (`TestcontainersConfiguration`, commit `92ffc3d`) – ❌ błędna:**

- kontener w polu `private static final`, startowany w bloku `static` – raz na JVM, bez `@Container`/`@Testcontainers`,
- `@Bean @ServiceConnection` **zwraca to pole** zamiast tworzyć nowy kontener → każdy kontekst dostaje ten sam kontener,
- **`@Bean(destroyMethod = "")`** – Spring sam wykrywa `close()` (kontener jest `AutoCloseable`) i wywołałby ją przy zamknięciu kontekstu (`@DirtiesContext`, wyrzucenie z cache'u), zabijając kontener innym kontekstom. Pusty `destroyMethod` to wyłącza,
  ❌ *Nieprawda w Spring Boot 4.2. Kontener i tak jest zamykany, patrz porównanie niżej.*
- sprząta Ryuk (niżej).

**Singleton container – wersja poprawna (`PostgresTestcontainer`):**

- interfejs ze statycznym polem `@ServiceConnection`; kontener startuje w inicjalizatorze pola (prywatna metoda statyczna), raz na JVM,
- test podłącza bazę przez `implements PostgresTestcontainer`, nie przez `@Import`,
- Spring Boot (`ServiceConnectionContextCustomizerFactory`) przeszukuje pola klasy testowej, jej nadklas i interfejsów, i rejestruje tylko beany `ConnectionDetails`. Kontener **nie jest beanem**, więc żaden kontekst go nie zamknie.

**Porównanie:**

| | Pierwsza wersja (`TestcontainersConfiguration`) | Wersja poprawna (`PostgresTestcontainer`) |
|---|---|---|
| Gdzie kontener | `static` pole w `@TestConfiguration` | `static` pole w interfejsie |
| Jak trafia do Springa | `@Bean @ServiceConnection` zwraca pole → **kontener jest beanem** | `@ServiceConnection` na polu → tylko beany `ConnectionDetails`, **kontener nie jest beanem** |
| Podpięcie w teście | `@Import(TestcontainersConfiguration.class)` | `implements PostgresTestcontainer` |
| Zamknięcie kontekstu (`@DirtiesContext`, cache) | `TestcontainersLifecycleBeanPostProcessor` woła `close()`, mimo `destroyMethod = ""` | nic się nie dzieje, kontener działa dalej |
| Następny kontekst | `start()` na zatrzymanym obiekcie → **nowy kontener, nowy port**; konteksty z cache'u łączą się ze starym → „connection refused” | ten sam kontener |
| Test z `@DirtiesContext` porównujący `getContainerId()` | ❌ różne ID | ✅ to samo ID |

**Dlaczego `destroyMethod = ""` nie wystarcza:** wyłącza tylko to, że Spring sam wykrywa `close()` na beanie `AutoCloseable`. Boot ma dodatkowo `TestcontainersLifecycleBeanPostProcessor` (`DestructionAwareBeanPostProcessor`), który zamyka każdy bean `Startable`, gdy jego definicja **nie** ma własnej metody niszczącej, a `""` oznacza właśnie jej brak. Wniosek: kontener, który ma żyć dłużej niż kontekst, nie może być beanem.

**Komentarz w kodzie albo tutorial ≠ faktyczne zachowanie.** Gdy coś zależy od wewnętrznej logiki frameworka, zajrzyj do źródeł: `*-sources.jar` w `~/.m2` (IntelliJ otwiera je sam) albo `javap -c` na klasie.

**`withReuse(true)` to coś innego** – zachowuje kontener między *uruchomieniami* JVM, wymaga `~/.testcontainers.properties`. Wygodne lokalnie, nie do CI.

**Alternatywa: `@ImportTestcontainers`** (Spring Boot) – statyczne pola z `@ServiceConnection` w osobnej klasie/interfejsie. ❌ Nie rozwiązuje problemu z zamykaniem: rejestruje pola jako beany (`TestcontainerFieldBeanDefinition`), więc kontener zostanie zamknięty razem z kontekstem, tak jak w pierwszej wersji.

### Ryuk

Pomocniczy kontener (`testcontainers/ryuk`), który Testcontainers uruchamia automatycznie przy pierwszym kontenerze – „sprzątacz”.

1. JVM trzyma z nim otwarte połączenie TCP.
2. Każdy kontener z testów dostaje etykietę z ID sesji.
3. Gdy połączenie zniknie (koniec testów, ale też `kill -9`, crash, przerwanie testów w IDE), Ryuk po kilku sekundach usuwa wszystkie kontenery/sieci/wolumeny z tą etykietą – i siebie.

Dzięki niemu singleton container (na którym nikt nie woła `stop()`) nie zostaje osierocony w Dockerze. W CI bez uprawnień do socketu Dockera wyłącza się go `TESTCONTAINERS_RYUK_DISABLED=true` – wtedy sprzątanie po swojej stronie.

**Ostrzeżenie `A Java agent has been loaded dynamically`** – Mockito ładuje agenta w trakcie testów, nowe JDK o tym ostrzegają. W przyszłych JDK trzeba będzie podpiąć agenta jawnie (Surefire `argLine`).

---

## Walidacja: DTO, encja i baza

*(2026-12-02, zadanie 1)*

**Trzy warstwy walidacji uzupełniają się, nie zastępują.**

| Warstwa | Co chroni | Przed czym |
|---|---|---|
| DTO (`@NotBlank`, `@Email`, `@Size`) | dane od użytkownika | złe wejście; czytelny błąd 400 |
| Encja (konstruktor z wymaganymi polami) | spójność obiektu w Javie | „pół-obiekt” zbudowany w kodzie |
| Baza (`NOT NULL`, `UNIQUE`, `CHECK`) | dane w tabeli | każdą drogę zapisu |

**Dlaczego samo DTO (Data Transfer Object) nie wystarcza:**

- Część kolumn nie pochodzi z DTO (`id`, `uuid`, `role`, `created_date`, `password_hash`), bo nadaje je aplikacja. Gdy zapomnę nadać `uuid`, zapis zatrzyma tylko `NOT NULL`.
- DTO to jedno wejście z wielu: bootstrap admina, testy, ręczny SQL, migracje, przyszłe endpointy. Przez bazę przechodzi wszystko.
- `NOT NULL` kosztuje praktycznie nic, a złe dane trudno potem odkręcić.

**Unikalność tylko w bazie – wyścig przy „check-then-insert”:** „sprawdź, czy e-mail istnieje, potem zapisz” przepuści dwie równoległe rejestracje, bo obie przejdą sprawdzenie. Zatrzyma je tylko unikalny indeks. Sprawdzenie w serwisie zostaje wyłącznie po to, żeby zwrócić ładny błąd (`EMAIL_TAKEN`). Naruszenie indeksu i tak trzeba obsłużyć (`DataIntegrityViolationException`).

**`CHECK` na kolumnie z enumem:**

- Za: chroni przed wartością spoza enuma (np. ręczne `'Admin'` zamiast `'ADMIN'`), na której Hibernate wysypie się przy odczycie. Hibernate 6.2+ sam generuje taki `CHECK`, gdy tworzy schemat.
- Przeciw: nowa stała w enumie wymaga migracji (`DROP/ADD CONSTRAINT`).
- Natywny `ENUM` w PostgreSQL – jeszcze więcej ceremonii przy zmianach, lepiej `varchar` + `CHECK`.

**Zasada:** DTO waliduje to, co mówi użytkownik. Baza pilnuje tego, co musi być prawdą zawsze.

---

## Czas: `Instant`, `LocalDateTime`, `LocalDate`

*(2026-12-03, zadanie 1)*

**Zasada: zdarzenie → `Instant` + `timestamptz`, data z kalendarza → `LocalDate`.** Przykłady: `createdAt` to zdarzenie (moment powstania konta), `weekStart` planu tygodniowego to data z kalendarza użytkownika.

**`LocalDateTime` = cyfry „ze ściany” bez strefy** – nie wskazuje konkretnego momentu. Problemy przy zapisie zdarzeń:

- `LocalDateTime.now()` bierze strefę domyślną JVM (laptop `Europe/Warsaw`, kontener zwykle UTC) → pomieszane dane, których nie da się odkręcić.
- Zmiana czasu: jesienią 02:30 występuje dwa razy, wiosną wcale → złe sortowanie i różnice czasu.
- Właściwy tylko dla czasu „ze ściany” bez miejsca (np. budzik na 7:00 niezależnie od strefy).

**`Instant` = punkt na osi czasu w UTC** – ta sama wartość na każdej maszynie. Strefę użytkownika stosuje się dopiero przy prezentacji (frontend, formatowanie odpowiedzi).

**PostgreSQL: `timestamptz` wbrew nazwie nie przechowuje strefy** – zapisuje moment w UTC i przelicza na strefę sesji przy odczycie. Odpowiednik `Instant`. Zwykły `timestamp` to odpowiednik `LocalDateTime`. Hibernate 6+ mapuje `Instant` domyślnie na `timestamp(6) with time zone`.

**`OffsetDateTime` / `ZonedDateTime` przy PostgreSQL nic nie dają** – baza nie zapisze ani przesunięcia, ani strefy; po odczycie dostaje się inne przesunięcie niż przy zapisie.

**Pułapka – precyzja:** `Instant` ma nanosekundy, PostgreSQL mikrosekundy. Po zapisie i odczycie wartość jest obcięta → test „zapisz, odczytaj, porównaj z oryginałem” nie przechodzi. Rozwiązanie: `truncatedTo(ChronoUnit.MICROS)` przy tworzeniu albo porównanie z tolerancją.

**Ściślej: PostgreSQL nadmiarowe cyfry zaokrągla, nie obcina** – wartość po odczycie może być nawet o 1 µs *większa* niż w obiekcie Javy. Dlatego obcinamy sami, zanim czas trafi do encji.

**`Clock.tick(base, duration)` – dekorator zegara:** pyta zegar bazowy o czas i zaokrągla wynik w dół do wielokrotności kroku (liczonej od epoki Unix).

- `Clock.tick(Clock.systemUTC(), Duration.ofNanos(1_000))`: `10:15:30.123456789` → `10:15:30.123456`.
- Nie czeka, nie usypia wątku i nie zatrzymuje czasu – każde wywołanie pyta zegar bazowy od nowa, tylko wynik jest „schodkowy”. Strefa jak w zegarze bazowym.
- Skróty: `Clock.tickMillis/tickSeconds/tickMinutes(zone)`; `tickMicros` nie istnieje, stąd wersja z `Duration`.
- U nas: bean `Clock` w `common` z krokiem 1 µs → każdy `Instant.now(clock)` ma już precyzję PostgreSQL, bez pamiętania o `truncatedTo`.

**Testowalność:** zamiast `Instant.now()` na sztywno – `Clock` jako bean i `Instant.now(clock)`, w testach `Clock.fixed(...)`.

---

## Spring Security: konfiguracja

*(2026-12-03, zadanie 1)*

**Podstawa:** klasa z `@Configuration` i bean `SecurityFilterChain` budowany z `HttpSecurity`. W Spring Boot `@EnableWebSecurity` nie jest potrzebne – włącza to autokonfiguracja.

**Spring Security 7 – tylko DSL z lambdami.** Stary styl łańcuchowy (`.authorizeHttpRequests().requestMatchers(...).and().csrf()...`) był deprecated w 6.x i w 7 zniknął. Każdy element konfiguruje się osobną lambdą: `http.authorizeHttpRequests(auth -> ...)`, `http.csrf(csrf -> ...)`. `http.build()` w 7.x nie rzuca już wyjątku checked – `throws Exception` ze starych tutoriali niepotrzebne.

**Reguły dostępu – wygrywa pierwsza pasująca**, sprawdzane od góry. Dlatego od najbardziej szczegółowej do najogólniejszej:

- `requestMatchers(HttpMethod.POST, "/api/auth/register").permitAll()` – z metodą HTTP, żeby otwierać tylko to, co faktycznie ma być publiczne.
- `requestMatchers("/api/**").authenticated()` – reszta API dla zalogowanych.
- `anyRequest().denyAll()` – zapomniany endpoint jest zamknięty, a nie otwarty.

Gdy reguła ogólna stoi wyżej niż szczegółowa, szczegółowa nigdy nie zadziała. Literówka w ścieżce `permitAll` objawia się tak samo: endpoint łapie się na `authenticated()`.

**`formLogin` i `httpBasic` są domyślnie włączone** – strona logowania HTML pod `/login` i Basic Auth (login + hasło w nagłówku każdego żądania, w przeglądarce natywne okienko). Przy własnym endpoincie logowania JSON wyłącza się oba: `http.formLogin(AbstractHttpConfigurer::disable)`.

**Pułapka: po wyłączeniu `formLogin` i `httpBasic` niezalogowany dostaje 403 zamiast 401.**

- *Entry point* decyduje, co odpowiedzieć niezalogowanemu na chronionym endpoincie. Wcześniej robiły to `formLogin` (przekierowanie na `/login`) i `httpBasic` (401).
- Po ich wyłączeniu zostaje domyślny `Http403ForbiddenEntryPoint`.
- Rozwiązanie: `exceptionHandling(ex -> ex.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))`.
- 401 = „nie wiem, kim jesteś” (zaloguj się), 403 = „wiem, ale nie wolno ci”. Frontend reaguje na nie inaczej.
- Później `HttpStatusEntryPoint` zastąpiony wersją z `ProblemDetail` – patrz „Obsługa błędów: `ProblemDetail`”.

**`AuthenticationEntryPoint` vs `AccessDeniedHandler`:**

- `AuthenticationEntryPoint` – niezalogowany na chronionym zasobie; woła go `ExceptionTranslationFilter`.
- `AccessDeniedHandler` – zalogowany bez uprawnień **oraz błędy CSRF**: `CsrfFilter` woła go bezpośrednio, także dla niezalogowanych. Chroni też wylogowanie, bo stoi w łańcuchu przed `LogoutFilter` (sam `LogoutFilter` nie ma `AccessDeniedHandler` i niczego nie odrzuca).
- `commence` (metoda entry pointu) = „rozpocznij uwierzytelnianie”: `formLogin` – przekierowanie na stronę logowania, `httpBasic` – 401 + `WWW-Authenticate: Basic` (okienko przeglądarki), OAuth2 – przekierowanie do dostawcy. W REST API nie ma czego rozpoczynać – po prostu 401, ekran logowania pokazuje frontend.

**`DelegatingPasswordEncoder` zamiast `BCryptPasswordEncoder`:**

- `PasswordEncoderFactories.createDelegatingPasswordEncoder()` zapisuje hash z prefiksem algorytmu: `{bcrypt}$2a$10$...` (68 znaków). Pod spodem dalej bcrypt.
- Po zmianie algorytmu (np. na argon2) stare hashe dalej działają – prefiks mówi, czym je sprawdzić. Goły `BCryptPasswordEncoder` zapisuje `$2a$10$...` bez tej informacji.
- Bcrypt liczy tylko pierwsze 72 **bajty** hasła (polskie litery w UTF-8 = 2 bajty); dłuższe Spring Security 7 odrzuca wyjątkiem → limit długości hasła w DTO.

**CSRF jest domyślnie włączony** – `POST` bez tokena dostaje 403 nawet przy `permitAll`. Nie wyłączać „na chwilę” (częsta rada w tutorialach, która zostaje na zawsze).

**Pułapka (Spring Boot 4): `@WebMvcTest` nie widzi security bez startera testowego.**

- Objaw: test `@WebMvcTest` z `@Import(WebSecurityConfig.class)` pada przy starcie kontekstu: `No qualifying bean of type 'HttpSecurity'`.
- Przyczyna: Boot 4 podzielił testy na moduły. `@WebMvcTest` jest w `spring-boot-starter-webmvc-test`, a autokonfiguracja security dla slice'ów testowych – w osobnym `spring-boot-security-test`. Goły `spring-security-test` (sam Spring Security, bez Boota) jej nie zawiera.
- Rozwiązanie: zależność `spring-boot-starter-security-test` (scope `test`) – dociąga `spring-boot-security-test` i `spring-security-test` (`csrf()`, `@WithMockUser`).
- `@Import(WebSecurityConfig.class)` w teście i tak warto zostawić – slice ładuje tylko wskazany kontroler, a test ma działać na prawdziwych regułach dostępu.

---

## CSRF

*(2026-12-03, zadanie 1)*

**Atak:** CSRF (Cross-Site Request Forgery) wykorzystuje to, że przeglądarka sama dołącza cookie do każdego żądania do danej domeny – niezależnie od tego, która strona je wywołała. Zalogowany użytkownik wchodzi na `zla-strona.com`, ta wysyła ukryty `POST` do naszego API, przeglądarka dokleja cookie sesyjne → backend widzi ważną sesję. Zła strona nie musi znać cookie ani czytać odpowiedzi.

**Dotyczy uwierzytelniania przez cookie** (sesja – nasz wybór). Token w nagłówku `Authorization` (JWT) tego problemu nie ma – przeglądarka sama nie dołącza nagłówków.

**`SameSite=Lax` to dodatkowa warstwa, nie zamiennik** – „ta sama witryna” obejmuje subdomeny, `Lax` przepuszcza GET z linku, są starsze przeglądarki.

**Obrona – double-submit cookie:**

1. Serwer ustawia cookie `XSRF-TOKEN` z losową wartością, celowo bez `HttpOnly`.
2. Frontend przy żądaniach zmieniających stan kopiuje wartość do nagłówka `X-XSRF-TOKEN`.
3. Serwer porównuje nagłówek z cookie; brak lub niezgodność → 403.

Zła strona nie podrobi nagłówka: przeglądarka wyśle cookie, ale odczytać go nie pozwoli same-origin policy, a własnego nagłówka do innej domeny nie da się wysłać bez zgody serwera (CORS).

**Sprawdzane są tylko POST/PUT/PATCH/DELETE** → twarda zasada: **GET nigdy nie zmienia stanu** (`GET /recipes/1/delete` byłby otwarty na atak).

**Login CSRF – dlaczego rejestracja i logowanie też wymagają tokena:** atakujący loguje ofiarę na *swoje* konto, ofiara nieświadomie zapisuje tam swoje dane. Dlatego `permitAll` nie wyłącza CSRF.

**Angular robi to sam** – `HttpClient` czyta cookie `XSRF-TOKEN` i dokleja `X-XSRF-TOKEN` do żądań zmieniających stan na ten sam origin. Stąd te nazwy.

**Spring Security 6+ – dwie komplikacje przy SPA:**

- **Maskowanie (ochrona przed BREACH):** token w renderowanych odpowiedziach jest mieszany przez XOR z losową wartością, a Angular wysyła surową wartość z cookie → potrzebny handler, który przyjmie surowy token z nagłówka.
- **Leniwe ładowanie:** token powstaje dopiero, gdy ktoś go odczyta w trakcie żądania → przy pierwszej wizycie cookie może w ogóle nie zostać ustawione.

**Rozwiązanie w Spring Security 7.2:**

- `http.csrf(csrf -> csrf.spa())` – ustawia `CookieCsrfTokenRepository.withHttpOnlyFalse()` i `SpaCsrfTokenRequestHandler` (surowy token z nagłówka). Sprawdzone w jarze: **nie** ładuje tokena z góry.
- Dlatego endpoint `GET /api/auth/csrf` (`permitAll`), wołany przez frontend przy starcie: parametr `CsrfToken` wstrzyknięty przez Spring MVC, wywołanie `getToken()` (wtedy token powstaje i trafia do cookie), odpowiedź 204.

**Test ręczny curlem:**

```bash
curl -i -c cookies.txt localhost:8080/api/auth/csrf
curl -i -b cookies.txt -H "X-XSRF-TOKEN: $(awk '/XSRF-TOKEN/ {print $7}' cookies.txt)" -H 'Content-Type: application/json' -d '{...}' localhost:8080/api/auth/register
```

Bez nagłówka `X-XSRF-TOKEN` → 403.

**Po zalogowaniu token się zmienia** (nowe cookie – token sprzed logowania przestaje pasować do cookie przeglądarki) – przy własnym logowaniu JSON trzeba o to zadbać jawnie.

**`CookieCsrfTokenRepository` nie trzyma stanu – serwer nie pamięta wydanych tokenów.**

- Walidacja to tylko porównanie: wartość cookie `XSRF-TOKEN` = wartość nagłówka `X-XSRF-TOKEN`. Serwer nie wie, czy token jest „stary”.
- Rotacja po logowaniu podmienia cookie w przeglądarce, ale nie unieważnia tokenu na serwerze. Stary token wysłany **w cookie i w nagłówku jednocześnie** przejdzie.
- Ochrona i tak działa: obca strona nie odczyta cookie i nie ustawi nagłówka, więc nie złoży zgodnej pary.
- Rotacja realnie chroni przed tym, że ktoś poznał token sprzed logowania i liczy, że będzie pasował do cookie po zalogowaniu (cookie ma już nowy token).
- **Pułapka w teście:** „stary token w cookie i nagłówku → 403” nie przejdzie, przyjdzie 204. Poprawny scenariusz to ten z przeglądarki: **nowe cookie + stary nagłówek** → 403 `INVALID_CSRF_TOKEN`.
- Inaczej działa `HttpSessionCsrfTokenRepository`: trzyma token w sesji, więc stary token jest odrzucany zawsze.

---

## Sesja i cookie: `/me`, `HttpOnly`, `Secure`, `SameSite`

*(2026-12-03, zadanie 1)*

**Sesja = klucz w cookie.** Po zalogowaniu serwer trzyma sesję w pamięci i odsyła cookie `JSESSIONID` z jej losowym ID. Przeglądarka dokleja je do każdego żądania. Kto ma `JSESSIONID`, ten jest zalogowany – flagi cookie pilnują, żeby klucz nie wyciekł i nie został użyty bez wiedzy właściciela.

**Po co `GET /api/users/me`:** cookie sesyjne ma `HttpOnly`, więc frontend go nie widzi. Po odświeżeniu strony Angular startuje od zera i nie wie, czy sesja żyje. Pyta więc serwer: 200 z `uuid`, `username`, `email`, `role` → zalogowany, 401 → ekran logowania. Login zwraca ten sam DTO, żeby nie wołać `/me` drugi raz. `/me` służy tylko UI – uprawnienia i tak sprawdza backend przy każdym żądaniu (podmiana `role` w przeglądarce pokaże przyciski admina, ale serwer odrzuci żądania).

| Flaga | Co robi | Przed czym chroni |
|---|---|---|
| `HttpOnly` | cookie niewidoczne dla JavaScriptu (`document.cookie`), nadal wysyłane z żądaniami | XSS (Cross-Site Scripting) – wstrzyknięty skrypt nie wykradnie sesji |
| `Secure` | cookie wysyłane tylko po HTTPS | podsłuch w sieci (publiczne Wi-Fi) |
| `SameSite` | czy cookie leci z żądaniem zainicjowanym przez inną stronę | CSRF – patrz sekcja „CSRF” |

**HTTPS = HTTP w tunelu TLS (Transport Layer Security)** – protokół szyfrujący połączenie (kłódka w pasku adresu). Bez niego cookie idzie otwartym tekstem.

**`SameSite`:** `Strict` – nigdy z obcej strony, nawet przy kliknięciu linku (wejście z maila wygląda jak wylogowanie); `Lax` – tylko przy zwykłej nawigacji linkiem, nie przy ukrytym POST ani żądaniu w tle; `None` – zawsze, wymaga `Secure`, potrzebne tylko między różnymi domenami. `Lax` to domyślne zachowanie nowoczesnych przeglądarek – ustawiamy jawnie, żeby od tego nie zależeć.

**`Secure` w dev po HTTP działa na `localhost`:** Chrome i Firefox traktują `http://localhost` jako bezpieczny kontekst i wysyłają tam cookie z `Secure`. Nie dotyczy `127.0.0.1` ani adresu IP w sieci lokalnej; Safari może się zachowywać inaczej. Dlatego `Secure` jest zawsze włączone – wariant „wyłączone w dev, włączane zmienną na produkcji” przy zapomnianej zmiennej daje niebezpieczną produkcję bez żadnego sygnału.

**Pułapka – reverse proxy z TLS:** Nginx kończy HTTPS i przekazuje żądanie do Springa zwykłym HTTP, więc dla Springa `request.isSecure()` = `false`. `JSESSIONID` tego nie odczuje (`Secure` wpisane w konfiguracji), ale `XSRF-TOKEN` dostaje `Secure` tylko przy żądaniu uznanym za HTTPS. Rozwiązanie: proxy dopisuje `X-Forwarded-Proto: https`, a `server.forward-headers-strategy` każe Springowi tym nagłówkom ufać.

**`server.servlet.session.cookie.*` dotyczy tylko `JSESSIONID`.** To cookie tworzy serwer (Tomcat) przy zakładaniu sesji. `XSRF-TOKEN` tworzy `CookieCsrfTokenRepository` Spring Security z własnymi ustawieniami (`setCookieCustomizer(...)`) – właściwości z YAML-a go nie obejmują.

**Flag cookie sesji nie sprawdzi MockMvc** – w `@WebMvcTest` nie ma serwera, więc nie powstaje `JSESSIONID`. Test flag tylko z prawdziwym serwerem: `@SpringBootTest(webEnvironment = RANDOM_PORT)`.

---

## Logowanie przez własny endpoint JSON

*(2026-12-03, zadanie 1)*

**Co `formLogin` robi za nas, a co przy własnym endpoincie trzeba zrobić ręcznie – w tej kolejności:**

1. `authenticationManager.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(email, hasło))` – zwraca `Authentication` z principalem; wynik trzeba przypisać.
2. `SessionAuthenticationStrategy.onAuthentication(...)` – `ChangeSessionIdAuthenticationStrategy` (nowe ID sesji, ochrona przed session fixation) + `CsrfAuthenticationStrategy` (unieważnienie tokenu sprzed logowania).
3. `SecurityContext`: `createEmptyContext()` → `setAuthentication` → `setContext` (bieżące żądanie) → **`securityContextRepository.saveContext(...)`** (sesja).
4. Odpowiedź.

**Pułapka: logowanie zwraca 200, a następne żądanie dostaje 401.** Od Spring Security 6 samo ustawienie kontekstu w `SecurityContextHolder` nie zapisuje go w sesji – brakuje `saveContext`. Repozytorium w kontrolerze i w filtrze musi być to samo (jeden bean, podpięty też przez `http.securityContext(...)`). Domyślne to `DelegatingSecurityContextRepository` (atrybut żądania + sesja HTTP).

**`UserDetailsService` i principal:**

- `loadUserByUsername(String)` – parametr to identyfikator logowania, u nas e-mail.
- **`UserDetails.getUsername()` ma zwracać to samo, czym się logujemy** (kontrakt z Javadoca). Spring ponownie ładuje użytkownika przez `loadUserByUsername(user.getUsername())` – remember-me, switch user, zmiana algorytmu hashowania przy logowaniu. Zwrócenie tam nicku działa przy samym logowaniu, ale te mechanizmy cicho by się psuły.
- Principal jako osobna klasa zamiast `User implements UserDetails` – encja nie wchodzi do API security ani do sesji.
- `CredentialsContainer` → `ProviderManager` po logowaniu woła `eraseCredentials()` i hash nie zostaje w sesji. Dlatego klasa, nie record (pola recordu są finalne).
- Rola jako `ROLE_` + nazwa – bez prefiksu `hasRole("ADMIN")` nie zadziała.

**`DaoAuthenticationProvider` sam chroni przed wyliczaniem kont:** `hideUserNotFoundExceptions = true` zamienia „brak konta” na `BadCredentialsException`, a dla nieistniejącego użytkownika i tak liczy bcrypt na fikcyjnym haśle (brak różnicy w czasie odpowiedzi).

**`AuthenticationManager` jako bean:** Spring Boot buduje provider z `UserDetailsService` + `PasswordEncoder`, ale nie wystawia managera do wstrzyknięcia. Jawnie: `new ProviderManager(new DaoAuthenticationProvider(userDetailsService))` + `setPasswordEncoder` (w Spring Security 7 `UserDetailsService` idzie do konstruktora).

**Pułapka: `BadCredentialsException` → 500.** Wyjątek powstaje w kontrolerze, nie w filtrze, więc trafia do `@RestControllerAdvice` i łapie go handler „nieoczekiwanych” wyjątków. Trzeba go złapać i zamienić na `DomainException(INVALID_CREDENTIALS)`.

**`getPrincipal()` jest `@Nullable`** (adnotacje JSpecify w Spring Security 7) – stąd ostrzeżenie IntelliJ przy rzutowaniu. Pattern matching `if (!(auth.getPrincipal() instanceof AuthenticatedUser user)) throw new IllegalStateException(...)` obsługuje i `null`, i zły typ. Sprawdzenie przed zapisem sesji – najpierw upewnić się, kogo logujemy.

**Nowy token CSRF w odpowiedzi logowania:** `CsrfAuthenticationStrategy` usuwa stare cookie, a nowy token jest leniwy (cookie powstaje dopiero przy odczycie). Odczyt `request.getAttribute(CsrfToken.class.getName())` → `getToken()` **po** strategii wysyła nowe `XSRF-TOKEN`. Parametr `CsrfToken` w metodzie kontrolera się do tego nie nadaje – Spring MVC wstrzykuje go przed wejściem do metody, czyli to jeszcze stary token.

**`csrf.spa()` tworzy własne repozytorium tokenów** – żeby strategia po logowaniu działała na tym samym, trzeba je nadpisać beanem: `csrf.spa().csrfTokenRepository(bean)`. Beany `CsrfTokenRepository` i `SessionAuthenticationStrategy` nie są automatycznie wpinane w filtry.

**Pułapka: `@RestController("/api/auth")` nie ustawia ścieżki** – wartość adnotacji to nazwa beana. Ścieżka: `@RequestMapping`.

---

## Wylogowanie (`LogoutFilter`)

*(2026-12-04, zadanie 1)*

**`/logout` jest domyślnie włączony** – bez konfiguracji `POST /logout` wyloguje i odpowie 302 na `/login?logout` (strona, której w API nie ma). Trzeba go przestawić (`http.logout(l -> l.logoutUrl(...))`) albo wyłączyć.

**Co `LogoutFilter` robi sam:**

- `SecurityContextLogoutHandler` – unieważnia sesję i czyści `SecurityContext`.
- `CsrfLogoutHandler` – usuwa token CSRF (`saveToken(null)` → cookie z `Max-Age=0`); dokłada go automatycznie `CsrfConfigurer`.
- CSRF obowiązuje – `CsrfFilter` stoi przed `LogoutFilter` (obca strona nie wyloguje użytkownika).
- `permitAll` dla URL-a wylogowania niepotrzebny – filtr działa przed autoryzacją.
- `deleteCookies("JSESSIONID")` – opcjonalnie; sesja i tak unieważniona, ale przeglądarka nie trzyma cookie z martwym ID.

**Pułapka: `CsrfLogoutHandler` tylko usuwa token.** W odróżnieniu od `CsrfAuthenticationStrategy` przy logowaniu nie podstawia nowego, leniwego tokenu do atrybutu żądania – odczyt atrybutu (sztuczka z logowania) zwróci stary token i nowe cookie nie powstanie. Trzeba jawnie: `repository.generateToken(request)` + `repository.saveToken(token, request, response)` we własnym `LogoutSuccessHandler`. Success handler działa po wszystkich `LogoutHandler`-ach, więc kolejność „usuń stary → zapisz nowy” jest pewna (kolejny `addLogoutHandler` zależałby od kolejności konfiguratorów).

**Wylogowanie bez sesji też zwraca 204** – filtr nie sprawdza, czy ktoś był zalogowany; operacja idempotentna, frontend nie obsługuje błędu przy wygasłej sesji. `authentication` w success handlerze jest wtedy `null` (`@Nullable`).

---

## Obsługa błędów: `ProblemDetail`

*(2026-12-03, zadanie 1)*

**`ProblemDetail`** – klasa Springa zgodna z RFC 9457. Odpowiedź błędu ma `Content-Type: application/problem+json` i pola standardowe: `type`, `title`, `status`, `detail`, `instance`. Wszystko inne (np. `errorCode`, `errors`) to **rozszerzenia** dodawane przez `problem.setProperty(...)`.

```json
{
  "type": "about:blank",
  "title": "Bad Request",
  "status": 400,
  "detail": "Request validation failed",
  "instance": "/api/auth/register",
  "errorCode": "VALIDATION_FAILED",
  "errors": [ { "field": "email", "message": "must not be blank" } ]
}
```

**Przepływ – kto za co odpowiada:**

- **Serwis** rzuca wyjątek domenowy (np. `EmailTakenException`) – mówi *co* poszło nie tak, nic nie wie o HTTP.
- **Kontroler** nie ma `try/catch` – wyjątek leci w górę.
- **`@RestControllerAdvice`** przechwytuje wyjątki ze wszystkich kontrolerów; metoda z `@ExceptionHandler(X.class)` zwraca `ProblemDetail`, a Spring sam ustawia status z `problem.getStatus()` i `Content-Type`.

**`extends ResponseEntityExceptionHandler`** – klasa bazowa Springa, która już zamienia standardowe wyjątki MVC na `ProblemDetail`: zły JSON (400), brak endpointu (404), zła metoda (405), błąd `@Valid` (400). Nadpisuje się tylko to, co chce się wzbogacić – np. `handleMethodArgumentNotValid` o listę błędów pól (`ex.getBindingResult().getFieldErrors()`), a gotowy `ProblemDetail` bierze się z `ex.getBody()`.

**`spring.mvc.problemdetails.enabled: true`** rejestruje domyślny handler, robiący to samo co pusty `ResponseEntityExceptionHandler`. Przy własnym advice dziedziczącym po tej klasie właściwość jest zbędna – domyślny handler się wycofuje.

**Dwa warianty wyjątków:**

- **Wyjątki domenowe bez HTTP + mapowanie w advice** (nasz wybór): bazowy wyjątek w `common` (kod błędu + rodzaj błędu), konkretne wyjątki w modułach, **jedna** metoda `@ExceptionHandler` dla bazowego. Moduły nie zależą od warstwy webowej, a mapowanie na status jest w jednym miejscu.
- **Wyjątek dziedziczy po `ErrorResponseException`** i sam niesie `ProblemDetail` – krócej (bez handlera), ale wyjątek domenowy zna statusy HTTP, czyli warstwa webowa przecieka do serwisu.

**Kod błędu (`errorCode`) to kontrakt z frontendem** – frontend decyduje po `errorCode` (np. które pole podświetlić), nie po tekście `detail`, który może się zmienić.

**Błędy Spring Security (401/403) nie trafiają do `@RestControllerAdvice`** – powstają w filtrach, zanim żądanie dotrze do kontrolera. Ten sam format dają im własne `AuthenticationEntryPoint` i `AccessDeniedHandler`.

- **Jak:** handler przekazuje `new DomainException(kod)` do `HandlerExceptionResolver` (`resolver.resolveException(request, response, null, exception)`) – odpowiedź buduje to samo advice co dla kontrolerów, a `common` nie zależy od Spring Security.
- **Pułapka:** wstrzyknięcie wymaga `@Qualifier("handlerExceptionResolver")` – `DefaultErrorAttributes` też implementuje `HandlerExceptionResolver`.
- **Dlaczego nie ręczna serializacja w handlerze:** format powstawałby w drugim miejscu, a mapper bez konfiguracji Springa zagnieżdża rozszerzenia w `"properties": {...}` zamiast płasko.
- **Osobny `INVALID_CSRF_TOKEN` (rozpoznanie: `exception instanceof CsrfException`)** – przy nim frontend może pobrać nowy token i ponowić żądanie; przy `ACCESS_DENIED` nie ma to sensu.

**Pułapka: `resolveException(...)` zwraca `null` → klient dostaje 200 z pustą treścią.**

- `null` = żaden resolver nie obsłużył wyjątku i nic nie zapisano do odpowiedzi. Entry point / handler kończy łańcuch filtrów, więc kontener wysyła domyślny status 200 – odmowa dostępu wygląda jak sukces (frontend nie przejdzie do logowania, monitoring pokaże 200).
- Kiedy: advice zawężone (`@RestControllerAdvice(basePackages = ...)`) – przy `handler = null` przestaje się stosować; brak advice w kontekście (wąski slice testowy, refaktoryzacja); zmieniony `@ExceptionHandler`; wyjątek w samym handlerze (resolver loguje „Failure in @ExceptionHandler” i zwraca `null`).
- Rozwiązanie – fallback: `if (resolved == null && !response.isCommitted()) response.setStatus(401 / 403)`.
- **`setStatus`, nie `sendError`:** `sendError` uruchamia przekierowanie kontenera na `/error`, które znowu przechodzi przez security – u nas `denyAll()`, czyli kolejna odmowa i niezrozumiałe logi.
- **`!response.isCommitted()`:** po wysłaniu nagłówków statusu nie da się zmienić – fallback tylko, gdy jeszcze można.

**Nie zwracać szczegółów technicznych** (stack trace, komunikaty wyjątków z bazy, nazwy constraintów) – to wyciek informacji o systemie.

---

## Konfiguracja: `@ConfigurationProperties` i zmienne środowiskowe

*(2026-12-04, zadanie 1 – pierwszy admin)*

**Relaxed binding:** rekord `@ConfigurationProperties(prefix = "app.admin")` sam dostaje wartości ze zmiennych środowiskowych `APP_ADMIN_EMAIL`, `APP_ADMIN_PASSWORD`, `APP_ADMIN_USERNAME` (wielkie litery, `_` zamiast `.`). Nic nie trzeba wpisywać do `application.yml`. Brak zmiennej → pole `null`.

**`${X}` bez wartości domyślnej wywala start**, gdy zmiennej brak. Dla ustawień opcjonalnych (admin może nie być skonfigurowany) lepszy rekord `@ConfigurationProperties` i jawna obsługa `null`. Wariant `${X:}` z pustym domyślnym działa, ale łamie zasadę „placeholdery sekretów bez wartości domyślnych”.

**Rejestracja rekordu package-private:** `@EnableConfigurationProperties(AdminProperties.class)` musi stać w tym samym pakiecie (np. na runnerze z `@Component`) – klasa główna aplikacji go nie widzi. `@ConfigurationPropertiesScan` na klasie głównej też działa, ale skanuje cały projekt dla jednej klasy.

**Domyślny `toString()` rekordu wypisuje wszystkie pola** – z hasłem. Wystarczy `log.info("{}", properties)` albo komunikat wyjątku i sekret ląduje w logach. Rekord z sekretem → własny `toString()` bez niego (to samo dla DTO z hasłem, np. `LoginRequest`).

**Bean Validation sama działa tylko przy `@Valid` w kontrolerze.** Obiekt zbudowany ręcznie (np. z konfiguracji) trzeba sprawdzić jawnie: wstrzyknięty `jakarta.validation.Validator` → `validator.validate(obj)` → przy niepustym wyniku wyjątek z listą `pole: komunikat` (bez wartości – mogą być sekretem). Te same adnotacje co w DTO = te same reguły (np. polityka haseł dla admina).

**`ApplicationRunner` uruchamia się w każdym `@SpringBootTest`** – brak opcjonalnej konfiguracji nie może wywalać startu, inaczej pada np. test „context loads”.

**Zmienne w dev:**

- IntelliJ: Run → Edit Configurations → *Environment variables* (`A=1;B=2`, spacje w wartościach bez cudzysłowów); zostaje lokalnie w `.idea/`.
- Terminal: `APP_ADMIN_EMAIL=... ./mvnw spring-boot:run` (jednorazowo) albo `export` na sesję; wartość ze spacjami w apostrofach.
- Plik `.env` przez `spring.config.import: optional:file:.env[.properties]` wymaga kluczy w formie właściwości (`app.admin.email=...`) – format `APP_ADMIN_EMAIL` Spring tłumaczy tylko dla prawdziwych zmiennych środowiskowych.
- Na produkcji: `environment:` / `env_file: .env` w `compose.yaml` (`.env` w `.gitignore`).

---

## Testy: slice'y i repozytoria

*(2026-12-03, zadanie 1)*

**`@WebMvcTest` nie ładuje `@Service`.** Gdy konfiguracja z `@Import` (np. `WebSecurityConfig`) potrzebuje beana z serwisu (`AuthenticationManager` → `UserDetailsService`), kontekst się nie podnosi: `No qualifying bean of type 'UserDetailsService'`. Rozwiązanie: `@MockitoBean UserDetailsService` w każdym slice z tą konfiguracją.

**Pułapka: `csrf()` ze `spring-security-test` zostawia ślad w kontekście.**

- Objaw: test z prawdziwym cookie `XSRF-TOKEN` + nagłówkiem przechodzi uruchomiony osobno, a w całej klasie dostaje 403.
- Przyczyna: `csrf()` na stałe podmienia repozytorium tokenów we współdzielonym `CsrfFilter` (na wersję trzymającą token w sesji), a kontekst testowy jest cache'owany.
- **Rozwiązanie zalecane: własny `RequestPostProcessor`** zamiast `csrf()` – ustawia prawdziwe cookie `XSRF-TOKEN` i ten sam token w nagłówku `X-XSRF-TOKEN`, jak przeglądarka. Repozytorium w `CsrfFilter` nie jest podmieniane, więc `@DirtiesContext` niepotrzebny, a testy nie zależą od kolejności (przykład: `csrfToken()` w `LoginControllerTest`).
- Pułapka w takim post-processorze: `request.setCookies(...)` **zastępuje** wszystkie cookie żądania – trzeba dokładać: `request.setCookies(ObjectUtils.addObjectToArray(request.getCookies(), cookie))`.
- Wyjście awaryjne: `@DirtiesContext(methodMode = BEFORE_METHOD)` na teście, który potrzebuje prawdziwego repozytorium cookie (świeży kontekst = wolniejsze testy).
- Ślad zostaje też w **innych klasach testowych** z tym samym kontekstem – ta sama konfiguracja (`@WebMvcTest(X.class)` + `@Import` + `@MockitoBean`) to ten sam klucz cache'u. Przykład: `csrf().useInvalidToken()` w `SecurityErrorResponseTest` sprawił, że `CsrfControllerTest` przestał dostawać cookie `XSRF-TOKEN`. Zły token lepiej podać prawdziwym cookie + niepasującym nagłówkiem `X-XSRF-TOKEN`.

**Pułapka: `@AuthenticationPrincipal` po cichu zwraca `null` przy innym typie principala.**

- Objaw: NPE w kontrolerze w teście z `@WithMockUser`.
- Przyczyna: `@WithMockUser` tworzy springowego `User`, nie własną klasę principala; resolver przy niezgodnym typie podaje `null`.
- Rozwiązanie: `.with(user(twójUserDetails))` z `SecurityMockMvcRequestPostProcessors` (przyjmuje dowolny `UserDetails`), a w kontrolerze `@AuthenticationPrincipal(errorOnInvalidType = true)` – zły typ rzuca `ClassCastException` z czytelnym komunikatem zamiast `null` (fail fast).

**Pułapka: w MockMvc ID sesji nie zmienia się po logowaniu.** Od Spring 7.1 `MockHttpServletRequest.isRequestedSessionIdValid()` = `true` tylko, gdy żądanie niesie ID sesji (jak przeglądarka w `JSESSIONID`). Bez tego `ChangeSessionIdAuthenticationStrategy` uznaje, że nie ma czego chronić. W teście: `.with(request -> { request.setRequestedSessionId(session.getId()); return request; })`.

**Klasy package-private w testach innego pakietu:** pomocnik (fixture) w tym samym pakiecie w `src/test` ma dostęp do konstruktorów package-private i wystawia publiczną metodę – kod produkcyjny bez zmian.

**Testy repozytoriów – kiedy mają sens:**

- Nie dają nic: składnia JPQL w `@Query` (Spring Data sprawdza przy starcie kontekstu), zgodność encji ze schematem (`ddl-auto: validate`), pochodne zapytania (`findByEmail`).
- Warto: ograniczenia bazy (unikalny `lower(username)` – jedyna ochrona przed wyścigiem), zapytania z regułami dostępu (widoczność przepisów), agregacje i złączenia, fetch join / N+1.
- Przy ograniczeniu sprawdzić **nazwę indeksu** w `getMostSpecificCause().getMessage()` – inaczej test przejdzie też, gdy zapis padnie z innego powodu (np. `NOT NULL`).

**`@DataJpaTest` w Spring Boot 4:** osobny starter `spring-boot-starter-data-jpa-test`, pakiet `org.springframework.boot.data.jpa.test.autoconfigure`. Z Testcontainers (`@ServiceConnection`) działa bez `@AutoConfigureTestDatabase(replace = NONE)` – Boot nie podmienia bazy na wbudowaną.
