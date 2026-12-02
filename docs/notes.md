# Notatki – czego się nauczyłem

Notatki do nauki: jak coś działa, pułapki, na które trafiłem, i dlaczego zrobiliśmy coś tak, a nie inaczej. Decyzje projektowe są w `plan.md`, tutaj jest „wiedza ogólna”.

## Spis treści

- [Spring Boot + Docker Compose](#spring-boot--docker-compose)
- [Maven: wersje zależności i BOM](#maven-wersje-zależności-i-bom)
- [Testcontainers](#testcontainers)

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
