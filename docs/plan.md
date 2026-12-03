# Plan aplikacji – wsparcie gotowania i żywienia

Status: dokument żywy – aktualizowany wraz z kolejnymi decyzjami.

Ten dokument opisuje cel, zakres i podjęte decyzje. Zadania, priorytety i pomysły „na przyszłość” są zebrane w `docs/backlog.md`.

## 1. Cel aplikacji

Aplikacja webowa wspierająca użytkownika w:

- przeglądaniu i zarządzaniu przepisami kulinarnymi (z danymi o wartości odżywczej),
- planowaniu tygodniowego jadłospisu (posiłki, pory, dni),
- automatycznym generowaniu listy zakupów na podstawie planu tygodnia,
- obsłudze wielu użytkowników (rejestracja, logowanie, dane prywatne per konto).

## 2. Stack technologiczny (ustalony)

- Backend: Java 25 + Spring Boot 4 (Spring Security, Spring Data JPA, Flyway)
- Baza danych: PostgreSQL
- Frontend: Angular (na razie odłożony na później)
- Konteneryzacja: Docker (backend + baza, docelowo pełne środowisko)
- Docelowo: hosting publiczny (aplikacja ma być kiedyś wystawiona na świat) → wymóg dbania o bezpieczeństwo od początku

## 3. Zakres funkcjonalny

### 3.1 Konta użytkowników

- rejestracja, logowanie, dane per użytkownik
- szczegóły: sekcja 6 „Uwierzytelnianie”, „Użytkownicy i role”

### 3.2 Przepisy

- przechowywanie przepisów
- wartości odżywcze na porcję: kalorie, białko, węglowodany, tłuszcze (na MVP tylko te 4; rozszerzenie – backlog `Later`)
- szczegóły: sekcja 6 „Przepisy i porcje”, „Wartości odżywcze – zakres”

### 3.3 Planowanie tygodniowe

- układanie planu posiłków dzień po dniu, z porami i liczbą posiłków
- szczegóły: sekcja 6 „Plan tygodniowy – struktura”

### 3.4 Lista zakupów

- generowanie zbiorczej listy zakupów na podstawie planu tygodnia (np. 7 dni x 3 posiłki = 21 posiłków → wspólna lista)
- szczegóły: sekcja 6 „Lista zakupów”, „Jednostki i przeliczanie”

### 3.5 Integracja z zewnętrznym API danych żywieniowych

- potrzeba źródła danych o wartościach odżywczych surowych składników (np. mięso na 100g → kcal, białko itd.)
- wybrane: USDA FoodData Central – patrz sekcja 6 „Dane żywieniowe / API”; rozważani też: Open Food Facts, Edamam, Spoonacular

## 4. Bezpieczeństwo (do doprecyzowania)

- uwierzytelnianie i autoryzacja (Spring Security) – mechanizm ustalony, patrz sekcja 6 „Uwierzytelnianie"
- hashowanie haseł – `DelegatingPasswordEncoder` (bcrypt), patrz sekcja 6 „Uwierzytelnianie"
- polityka haseł – min. 12 znaków, maks. 72 bajty, bez reguł składu, patrz sekcja 6 „Uwierzytelnianie"
- ochrona CSRF – `CookieCsrfTokenRepository`, patrz sekcja 6 „Uwierzytelnianie"
- ochrona przed typowymi podatnościami (OWASP Top 10)
- zarządzanie sekretami (klucze API, dane dostępowe do bazy) – nie w repo: zmienne środowiskowe, `.env` w `.gitignore`, patrz sekcja 6 „Baza danych i migracje"
- HTTPS na produkcji – na reverse proxy, etap wdrażania (backlog)
- *(reszta do ustalenia: m.in. ochrona logowania przed brute force – backlog `Next`, walidacja wejścia, nagłówki bezpieczeństwa)*

## 5. Status ustaleń ogólnych

Wszystkie pytania planu ogólnego i sesji technicznej rozstrzygnięte – patrz sekcja 6 „Decyzje podjęte".

## 6. Decyzje podjęte

### Architektura backendu

- Podział pakietów **feature-based, płasko wewnątrz modułu**: `user`, `ingredient`, `recipe`, `mealplan`, `shoppinglist` + `security` (konfiguracja Spring Security) i `common`
  (tylko to, co faktycznie wspólne: wyjątki, obsługa błędów, wspólne typy).
- Enkapsulacja przez widoczność package-private: moduł wystawia na zewnątrz tylko serwis (fasadę) i DTO; encje i repozytoria pozostają wewnątrz modułu.
- Kierunek zależności zgodny z kolejnością budowy, **bez cykli**: `shoppinglist → mealplan → recipe → ingredient`, wszystkie mogą zależeć od `user`.
- Relacje JPA tylko wewnątrz modułu (np. `Recipe → RecipeIngredient`); **między modułami referencja przez ID** (np. `Long ingredientId`). Zapytania łączące dane z kilku modułów
  (np. agregacja listy zakupów) – przez join po encjach bez relacji (Hibernate 6) lub przez serwisy modułów.
- Moduł, który urośnie (np. `ingredient` z klientem USDA), dzielimy na podpakiety dopiero wtedy, gdy zajdzie potrzeba.
- Lombok dopuszczony do redukcji boilerplate'u (konstruktory, loggery); wersja zarządzana przez Spring Boota. Na encjach bez `@Data` / `@EqualsAndHashCode` / `@ToString` –
  `equals/hashCode` oparte na `uuid` pisane ręcznie, a generowany `toString` dotykałby leniwych relacji.
- Odrzucona alternatywa: architektura warstwowa (`controller/service/repository`) – kod jednej funkcji rozrzucony po pakietach, brak możliwości pilnowania granic modułów.
- Odrzucona alternatywa: feature-based z warstwami wewnątrz modułu (styl heksagonalny/DDD) – przerost formy nad treścią przy CRUD-owym MVP, a podpakiety wymuszają `public` i
  odbierają enkapsulację package-private.
- Odrzucona alternatywa: `@ManyToOne` między modułami – wygodniejsze, ale encje stają się publicznym API modułu.

### Uwierzytelnianie

- Mechanizm: **sesja + cookie (stateful)**. Cookie sesyjne z flagami `HttpOnly`, `Secure`, `SameSite`.
- Ochrona CSRF przez `CookieCsrfTokenRepository` (cookie `XSRF-TOKEN` → nagłówek `X-XSRF-TOKEN`, obsługiwane natywnie przez Angulara).
- Logowanie przez własny endpoint REST z JSON-em (`POST /api/auth/login`, `AuthenticationManager` + jawny zapis kontekstu przez `SecurityContextRepository`), nie `formLogin`.
- Logowanie zwraca 200 z danymi zalogowanego użytkownika (`uuid`, `username`, `email`, `role`) – ten sam DTO co `GET /api/users/me`. Wylogowanie: `POST /api/auth/logout` → 204.
- `GET /api/users/me` – dane zalogowanego użytkownika; frontend sprawdza nim sesję po odświeżeniu strony (niezalogowany → 401).
- Cookie sesyjne: `Secure` zawsze włączone (także w dev – przeglądarki traktują `http://localhost` jako bezpieczny kontekst), `SameSite=Lax`, `HttpOnly` (domyślnie). Bez osobnego profilu dev.
- Odrzucona alternatywa: `GET /api/auth/session` z odpowiedzią 200 także dla niezalogowanego – wyjątek w regułach security i drugi kształt odpowiedzi.
- Odrzucona alternatywa: `Secure` domyślnie wyłączone i włączane zmienną na produkcji – pominięcie zmiennej daje niebezpieczną produkcję.
- Po zalogowaniu (i wylogowaniu) token CSRF jest unieważniany, a nowy backend wysyła od razu w odpowiedzi (`Set-Cookie: XSRF-TOKEN`) – frontend nie musi ponownie wołać `GET /api/auth/csrf`.
- Odrzucona alternatywa: frontend woła ponownie `GET /api/auth/csrf` po zalogowaniu i wylogowaniu – zero kodu w backendzie, ale cichy wymóg po stronie frontendu (zapomniany → 403 dopiero przy pierwszym zapisie).
- Odrzucona alternatywa: filtr wymuszający wydanie tokenu przy każdym żądaniu – dodatkowy filtr na całe API dla rzadkiej sytuacji, endpoint `/api/auth/csrf` traci sens.
- Hasła kodowane przez `DelegatingPasswordEncoder` (domyślnie bcrypt).
- Polityka haseł (zgodnie z NIST SP 800-63B): **liczy się długość** – min. 12 znaków (code pointów), maks. 72 bajty w UTF-8 (limit bcrypt; dłuższe hasło
  Spring Security odrzuca wyjątkiem). Bez reguł składu (wielka litera, cyfra, znak specjalny) i bez ograniczania znaków – dozwolone spacje, polskie litery, Unicode
  (hasła-frazy). Hasła nie są przycinane. Własna adnotacja Bean Validation `@ValidPassword` w module `user`. Sprawdzanie haseł na liście wycieków – backlog `Later`.
- Odrzucona alternatywa: reguły składu + tylko ASCII – NIST ich nie zaleca (przewidywalne wzorce typu `Haslo123!`), blokują polskie znaki i hasła-frazy.
- Odrzucona alternatywa: limit długości w znakach zamiast w bajtach – przy znakach spoza ASCII hasło mieszczące się w limicie mogłoby przekroczyć 72 bajty bcrypt.
- Sesje przechowywane w pamięci na MVP (jedna instancja); współdzielony magazyn sesji – dopiero na etapie wdrażania (backlog).
- Brak CORS: w dev proxy Angulara, na produkcji reverse proxy – frontend i API z jednego originu.
- Rejestracja na MVP: e-mail + hasło, **bez weryfikacji e-maila i resetu hasła** (wymagają wysyłki maili – backlog `Next`).
- Odrzucona alternatywa: JWT (stateless) – bezpieczna wersja (refresh tokeny, rotacja, unieważnianie, przechowywanie po stronie przeglądarki) jest wyraźnie bardziej złożona przy
  niewielkim zysku dla SPA z jednym backendem; zostaje w backlogu jako ćwiczenie / na wypadek drugiego klienta.
- Odrzucona alternatywa (na MVP): zewnętrzny dostawca tożsamości / OAuth2 (Keycloak, Google) – dodatkowa infrastruktura, a plan zakłada własną rejestrację; logowanie przez Google
  zostaje w backlogu jako ćwiczenie na później.

### Obsługa błędów API

- Wszystkie błędy API w formacie **`ProblemDetail` (RFC 9457)**: `type`, `title`, `status`, `detail` + rozszerzenia.
- Stabilny kod błędu jako rozszerzenie `errorCode` (np. `EMAIL_TAKEN`, `USERNAME_TAKEN`, `VALIDATION_FAILED`) – frontend opiera się na `errorCode`, nie na tekście `detail`. Błędy
  walidacji pól jako rozszerzenie z listą par pole → komunikat.
- Obsługa w `common` (`@RestControllerAdvice`). Błędy Spring Security (401/403) w tym samym formacie przez własne `AuthenticationEntryPoint` i `AccessDeniedHandler` (powstają
  w filtrach, poza kontrolerami).
- Odpowiedzi błędów bez szczegółów technicznych (stack trace, komunikaty wyjątków).
- Język API: **angielski, stały** (`spring.web.locale: en`, `spring.web.locale-resolver: fixed`) – komunikaty walidacji nie zależą od nagłówka `Accept-Language` ani locale
  maszyny. Tłumaczenia dla użytkownika robi frontend na podstawie `errorCode`.
- Jeden wyjątek domenowy `DomainException` (w `common`) z `ErrorCode`; każdy `ErrorCode` niesie rodzaj błędu (`ErrorType`: `NOT_FOUND`, `CONFLICT`, …) i domyślny komunikat.
  Moduły nie zależą od HTTP; mapowanie `ErrorType` → status HTTP – jedna metoda `@ExceptionHandler` w `@RestControllerAdvice` (`extends ResponseEntityExceptionHandler`).
- Odrzucona alternatywa: osobna podklasa wyjątku na każdy błąd (np. `EmailTakenException`) – więcej klas bez zysku (advice i tak ma jedną metodę dla bazowego wyjątku),
  kod błędu i status mogą się rozjechać.
- Odrzucona alternatywa: wyjątki dziedziczące po `ErrorResponseException` (niosące `ProblemDetail`) – krócej, ale warstwa webowa przecieka do modułów domenowych.
- Odrzucona alternatywa: własny format błędów – wymyślanie standardu na nowo; kody błędów i tak mieszczą się w `ProblemDetail`.
- Odrzucona alternatywa: domyślne błędy Spring Boota (`/error`) – niespójny format, ryzyko wycieku szczegółów, nieczytelne błędy walidacji.

### Baza danych i migracje

- Schemat bazy zarządzany wyłącznie przez **Flyway** (migracje jako pliki SQL w `db/migration`, np. `V1__create_users.sql`).
- Zastosowanej migracji nigdy się nie edytuje – każda zmiana schematu to nowy plik migracji.
- Hibernate w trybie `ddl-auto=validate` – sprawdza przy starcie zgodność encji ze schematem, nie modyfikuje go.
- **Identyfikatory encji – hybryda:** wewnętrzny klucz główny `Long` (generowany z `SEQUENCE`) używany do kluczy obcych, złączeń i referencji między modułami – nigdy nie
  wychodzi poza backend. Encje adresowane z API (zasada: „UUID ma to, co ma swój URL” – np. `User`, `Ingredient`, `Recipe`, plan tygodniowy i posiłki, lista zakupów i jej
  pozycje) mają dodatkowo publiczny identyfikator UUID v7 (kolumna `uuid` typu `uuid`, unikalny indeks, generowany w aplikacji przy tworzeniu encji) – jedyny identyfikator
  widoczny w API. Tabele czysto wewnętrzne mają tylko `Long`. `equals/hashCode` encji oparte na `uuid`. Zewnętrzne identyfikatory (np. `fdcId` z USDA) – osobne kolumny
  z ograniczeniem unikalności, nie klucz.
- Odrzucona alternatywa: tylko `Long` – przewidywalne, wyliczalne ID w publicznym API.
- Odrzucona alternatywa: tylko UUID (v4/v7) – prostsze (jeden identyfikator), ale większe klucze obce i złączenia; wybrano rozdzielenie identyfikatora wewnętrznego od publicznego.
- Odrzucona alternatywa: UUID dla wszystkich encji, także wewnętrznych – dodatkowe kolumny i indeksy bez celu.
- Sekrety (dane dostępowe do bazy na produkcji, klucze API) wyłącznie ze zmiennych środowiskowych: placeholdery `${…}` bez wartości domyślnych, plik `.env` w `.gitignore`.
  W dev dane bazy pochodzą z lokalnego `compose.yaml` (jawne hasła dev, tylko lokalnie).
- W dev baza uruchamiana automatycznie przez moduł `spring-boot-docker-compose` (start aplikacji podnosi kontener i konfiguruje połączenie; zależność tylko na czas
  developmentu). Serwis backendu w `compose.yaml` – pod osobnym profilem compose, żeby przy starcie z IDE nie uruchamiać drugiej kopii aplikacji.
- Open Session In View wyłączone (`spring.jpa.open-in-view: false`) – sesja Hibernate i dostęp do bazy kończą się w warstwie serwisu; dane potrzebne w odpowiedzi API
  ładowane jawnie (DTO, fetch join), bez leniwego doładowywania w kontrolerze.
- Odrzucona alternatywa: domyślne OSIV włączone – maskuje problemy z lazy loadingiem (N+1, zapytania poza transakcją) i trzyma połączenie z bazą do końca żądania HTTP.
- Odrzucona alternatywa: Liquibase – więcej ceremonii, a niezależność od silnika bazy nie jest potrzebna (PostgreSQL ustalony).
- Odrzucona alternatywa: `ddl-auto=update` – niekontrolowane zmiany schematu, nie do użycia na produkcji.
- Odrzucona alternatywa: ręczne uruchamianie kontenera z bazą przed startem aplikacji – działa, ale wymaga pamiętania o kolejności i dublowania danych połączenia.

### Testy

- Piramida testów: najwięcej testów jednostkowych (JUnit + AssertJ, ewentualnie Mockito) dla logiki domenowej (przeliczanie porcji, wartości odżywcze, agregacja listy zakupów);
  testy slice (`@DataJpaTest` dla repozytoriów i zapytań, `@WebMvcTest` dla kontrolerów i reguł security); nieliczne pełne `@SpringBootTest` dla kluczowych scenariuszy.
- Testy z bazą na prawdziwym PostgreSQL przez **Testcontainers** (`@ServiceConnection`), z kontenerem współdzielonym między testami (start raz na przebieg).
- Odrzucona alternatywa: H2 in-memory – inna baza niż produkcyjna (dialekt, typy, ograniczenia), ryzyko niekompatybilności z migracjami pisanymi pod PostgreSQL.

### Użytkownicy i role

- Role: `USER`, `ADMIN` (na start; ewentualne dalsze role – do rozważenia w przyszłości).
- Admin może dodawać przepisy „bazowe/oficjalne" aplikacji.
- Zwykły user może dodawać własne przepisy i decydować o ich widoczności: `PRIVATE` (tylko dla niego) lub `PUBLIC` (widoczne dla wszystkich).
- Przy przepisie zawsze widoczna informacja o autorze / pochodzeniu (oficjalny vs. dodany przez użytkownika X).
- `username` (publiczny nick, nie login – logowanie e-mailem) unikalny bez rozróżniania wielkości liter (unikalny indeks na `lower(username)` – gdy istnieje „Kasia”, nie można
  dodać „kasia”; zapisywana jest oryginalna pisownia), wartość przycinana z białych znaków, ograniczona długość; na MVP niezmienny po rejestracji.
- Pierwszy (i na MVP jedyny) `ADMIN` tworzony przy starcie aplikacji (`ApplicationRunner`) z danych ze zmiennych środowiskowych (e-mail, hasło, `username`) – tylko gdy
  w bazie nie ma jeszcze admina (idempotentnie). Brak zmiennych → brak admina + ostrzeżenie w logu, bez błędu startu. Rejestracja zawsze tworzy `USER`; brak endpointu do
  zmiany ról na MVP.
- Odrzucona alternatywa: nieunikalny `username` – dwóch autorów o tym samym nicku nie do odróżnienia przy przepisie.
- Odrzucona alternatywa: nick z automatycznym dopiskiem (np. `Kasia#4821`) – unikalność bez konfliktów, ale przerost formy na MVP.
- Odrzucona alternatywa: unikalność `username` z rozróżnianiem wielkości liter – prostsze (zwykły `UNIQUE`), ale „kasia” obok „Kasia” pozwala podszywać się pod autora.
- Odrzucona alternatywa: admin tworzony migracją Flyway z gotowym hashem hasła – hash w repo, to samo hasło we wszystkich środowiskach, dane środowiskowe wymieszane ze schematem.
- Odrzucona alternatywa: ręczne nadanie roli w bazie (`UPDATE`) – najprostsze, ale ręczny krok przy każdym nowym środowisku.

### Przepisy i porcje

- Wartości odżywcze przepisu liczone na podstawie składników (gramatura) + danych ze słownika/API składników – NIE wpisywane ręcznie dla całego przepisu.
- Przepis przechowywany dokładnie tak, jak podał go autor: pole `base_servings` (liczba porcji zdefiniowana przez autora) + lista składników z gramaturą dla tej liczby porcji.
- Wybór liczby porcji przez użytkownika (np. co 0,5) → przeliczanie „w locie" (współczynnik = żądane_porcje / base_servings), bez modyfikacji oryginalnego przepisu w bazie.
- Odrzucona alternatywa: normalizowanie przepisu do 1 porcji przy zapisie – gorsze ze względu na czytelność i podwójne zaokrąglenia.

### Dane żywieniowe / API

- MVP od razu z integracją zewnętrznego API składników (nie odkładamy tego na etap 2).
- Na start wystarczą generyczne/bazowe składniki (kurczak, ryż, cebula itd.) – bez wsparcia konkretnych produktów markowych/sklepowych na razie (możliwy temat na przyszłość,
  backlog).
- Wybrane API: **USDA FoodData Central** (darmowe, dobre dane dla generycznych/surowych składników, wystarczające przy braku potrzeby wsparcia produktów markowych).
- Powiązanie składnika z USDA: **lokalny słownik składników w bazie aplikacji**, bez zapytań do USDA na żywo – użytkownik wybiera składnik wyłącznie z lokalnej listy
  (wyszukiwarka/autouzupełnianie po bazie aplikacji).
- Zasilanie słownika: **jednorazowy import + ponowny import na żądanie admina** (upsert po `fdcId`). Dane generycznych składników w USDA zmieniają się rzadko, więc cykliczna
  synchronizacja nie jest potrzebna. Źródło importu (API czy pliki bulk USDA) – do wyboru przy implementacji modułu 2.
- Zakres słownika: **wyselekcjonowana lista podstawowych składników** (rząd wielkości 200–300 na start) z **ręcznym mapowaniem polska nazwa → `fdcId`** – rozwiązuje brak
  polskich nazw w USDA i nie zaśmieca wyszukiwarki tysiącami pozycji.
- Odrzucona alternatywa: zapytania do USDA na żywo przy dodawaniu przepisu – zależność od dostępności i limitów API, niespójne nazwy, trudniejsza agregacja listy zakupów.
- Odrzucona alternatywa: codzienna / zaplanowana synchronizacja – ponowne pobieranie praktycznie niezmiennych danych.
- Odrzucona alternatywa: import całego zbioru USDA z automatycznym tłumaczeniem nazw – wątpliwa jakość tłumaczeń, kolejna integracja.
- Brakujący składnik na MVP: dodaje go admin (endpoint admina do dodawania i mapowania składników – potrzebny i tak do utrzymania wyselekcjonowanej listy); użytkownik nie ma
  w aplikacji mechanizmu zgłoszeń (zgłaszanie brakujących składników – backlog `Next`).
- Odrzucona alternatywa (na MVP): prywatne składniki użytkownika z ręcznie wpisanymi wartościami na 100 g – problem widoczności (publiczny przepis z prywatnym składnikiem
  innego użytkownika), słabsza jakość danych, trudniejsza agregacja listy zakupów; backlog `Later`.

### Moderacja przepisów

- Bez mechanizmu PENDING_APPROVAL – przepis oznaczony przez usera (w tym admina) jako publiczny staje się widoczny od razu.
- Admin, oprócz dodawania przepisów oficjalnych/globalnych, może też dodawać przepisy prywatne wyłącznie dla siebie (tak jak zwykły user).
- Rola ADMIN pozostaje zdefiniowana pod kątem przyszłych funkcji dostępnych tylko dla administratora (jeszcze nie sprecyzowanych – backlog na przyszłość).

### Wartości odżywcze – zakres

- Na MVP śledzimy tylko 4 podstawowe wartości: kcal, białko, węglowodany, tłuszcz. Rozszerzenie o błonnik/cukry/sód/witaminy – backlog na przyszłość.
- Węglowodany w definicji europejskiej (**bez błonnika**, zgodnie z etykietami w UE): przy imporcie `węglowodany = Carbohydrate, by difference (USDA) − błonnik`.
- Składnik przechowuje dodatkowo błonnik (potrzebny do przeliczenia; na MVP niewyświetlany, gotowy pod przyszłe rozszerzenie wartości odżywczych).
- Kalorie przejmowane z USDA bez przeliczania (różnice współczynników USA/UE pomijalne).
- Odrzucona alternatywa: węglowodany jak w USDA (z błonnikiem) – rozjazd z polskimi etykietami i aplikacjami, szczególnie dla warzyw i strączków.

### Plan tygodniowy – struktura

- Na MVP struktura „sztywna": użytkownik ustala jedną strukturę posiłków (pory, liczba posiłków) i jest ona powielana na wszystkie 7 dni tygodnia jako punkt startowy.
- WAŻNE (decyzja architektoniczna): mimo sztywnego UI na starcie, model danych od razu projektujemy tak, żeby każdy dzień tygodnia miał własną, niezależną listę posiłków (pora +
  przepis + liczba porcji) – NIE jako jedna wspólna struktura narzucona na cały tydzień na poziomie bazy. Dzięki temu przejście na pełną elastyczność (różna liczba posiłków w różne
  dni) w przyszłości to zmiana tylko w logice/UI, bez migracji schematu bazy.

### Cele dzienne (kalorie/makra) – odłożone na przyszłość

- Funkcja ustawiania celu dziennego (kcal/makra) i porównywania go z planem – potwierdzona jako pożądana, ale NIE wchodzi w MVP. W MVP plan tygodniowy to tylko „co i kiedy jem",
  bez odniesienia do celu.

### Lista zakupów

- Lista zakupów agreguje te same składniki z różnych przepisów w tygodniu w jedną pozycję: wszystkie wystąpienia składnika przeliczane na gramy, sumowane i prezentowane
  w jednostce domyślnej składnika (np. jajka 3 szt + 100 g → 250 g → 5 szt) – patrz „Jednostki i przeliczanie".
- Ilości w sztukach na liście zakupów zaokrąglane w górę (2,4 szt → 3 szt). Zaokrąglenie dotyczy tylko listy zakupów, nie wartości odżywczych.
- Odrzucona alternatywa: sumowanie tylko w ramach tej samej jednostki (bez przeliczania) – ten sam składnik w różnych jednostkach dawałby kilka pozycji na liście.
- Backlog na przyszłość: możliwość przełączania widoku listy zakupów między „zsumowany" a „per przepis" (rozbicie z powrotem na to, z jakiego przepisu pochodzi dana pozycja).
- Jednostki na MVP ograniczone do wagowych/objętościowych/sztukowych: gram (g), mililitr (ml), sztuka (szt). Jednostki „kuchenne" (łyżka, szklanka itp.) świadomie pominięte na
  MVP – ewentualny temat na przyszłość (konwersja jednostek).
- Lista zakupów ma mechanizm odznaczania pozycji jako „kupione" (checkbox). WAŻNE: stan odznaczenia musi być trwały i przechowywany w backendzie (flaga per pozycja listy, per
  user), a nie tylko lokalnie na froncie – żeby przetrwał zamknięcie aplikacji / zmianę urządzenia. Domyślnie po wygenerowaniu listy wszystkie pozycje są nieodznaczone.

### Jednostki i przeliczanie

- Składnik przechowuje przeliczniki: waga sztuki w gramach (`gramsPerPiece`, opcjonalna), gęstość w g/ml (`gramsPerMl`, opcjonalna) oraz jednostkę domyślną (`defaultUnit`) –
  używaną na liście zakupów.
- Dozwolone jednostki składnika w przepisie: g – zawsze; ml – tylko gdy składnik ma gęstość; szt – tylko gdy ma wagę sztuki. Walidacja przy zapisie przepisu.
- Przeliczniki uzupełniane ręcznie przy mapowaniu wyselekcjonowanej listy składników (pomocniczo: porcje z wagą w USDA, `foodPortions`).
- Przepis przechowuje ilość w jednostce podanej przez autora; wartości odżywcze liczone jako: ilość × przelicznik → gramy → wartości na 100 g.
- Waga sztuki to wartość średnia; przy składnikach niejednoznacznych o znaczeniu „sztuki” rozstrzyga nazwa w słowniku (np. „czosnek (ząbek)”).
- Odrzucona alternatywa: jedna stała jednostka na składnik – zbyt sztywne dla autora przepisu.
- Odrzucona alternatywa: zapis wszystkich ilości w gramach (ml/szt tylko w UI) – łamie zasadę przechowywania przepisu w formie autora, zaokrąglenia przy odczycie.
- Odrzucona alternatywa: ml = g dla wszystkich składników i brak wartości odżywczych dla sztuk – duże błędy (olej, miód, mąka), bezużyteczne dla składników liczonych w sztukach.

### Model danych (szkic)

Encje, relacje i kierunki referencji. Pełna lista kolumn powstaje w migracjach przy implementacji każdego modułu. Konwencja: każda encja ma `id: Long` (PK); 🔑 = encja ma też
publiczny `uuid`; `→ xId` = referencja przez `Long` do innego modułu (w bazie zwykły klucz obcy z ograniczeniem – referencja przez ID dotyczy tylko mapowania JPA).

- **`user`**
  - 🔑 **User**: `email` (unikalny), `passwordHash`, `role` (`USER`/`ADMIN`, jedna rola na użytkownika), `username` (nick podawany przy rejestracji, unikalny bez rozróżniania wielkości liter, niezmienny na MVP – jedyna publicznie
    widoczna informacja o autorze; e-mail nigdy nie jest pokazywany publicznie), `createdAt`.
- **`ingredient`**
  - 🔑 **Ingredient**: `namePl` (unikalna), `fdcId` (unikalny), `usdaDescription` (oryginalny opis z USDA – do weryfikacji mapowania); wartości na 100 g: `kcal`, `protein`,
    `carbohydrates` (bez błonnika), `fat`, `fiber`; przeliczniki: `gramsPerPiece`, `gramsPerMl`, `defaultUnit`. Wartości to kopia z importu, aktualizowana przy ponownym imporcie.
- **`recipe`**
  - 🔑 **Recipe**: `→ authorId` (User), `title`, `instructions`, `baseServings`, `visibility` (`PRIVATE`/`PUBLIC`), `official` (flaga ustawiana wyłącznie przez `ADMIN`),
    `createdAt`, `updatedAt`.
    - 1:N **RecipeIngredient** (bez `uuid` – edytowany razem z przepisem): `amount`, `unit` (`G`/`ML`/`PIECE`), `position`, `→ ingredientId`.
  - Wartości odżywcze przepisu nie są przechowywane – liczone w locie z `RecipeIngredient` i `Ingredient`.
- **`mealplan`**
  - 🔑 **WeeklyPlan**: `→ ownerId`, `weekStart` (poniedziałek konkretnego tygodnia kalendarzowego; unikalne per użytkownik).
    - 1:7 **DayPlan** (bez `uuid` – adresowany naturalnie przez plan i `dayOfWeek`): `dayOfWeek`.
      - 1:N 🔑 **Meal**: `name` (pora, np. „śniadanie"), `position`, `→ recipeId` (opcjonalny – pusty slot), `servings` (krok 0,5).
  - **MealSlotTemplate**: `→ ownerId`, `name`, `position` – struktura posiłków użytkownika, z której powstaje każdy nowy tydzień (każdy dzień dostaje własną kopię w `Meal`).
- **`shoppinglist`**
  - 🔑 **ShoppingList**: `→ ownerId`, `→ weeklyPlanId` (jedna lista na plan), `generatedAt`.
    - 1:N 🔑 **ShoppingListItem**: `→ ingredientId`, `quantity` (w `defaultUnit` składnika, sztuki zaokrąglone w górę), `unit`, `checked`.
  - Lista zapisana w bazie (snapshot), nie liczona w locie – wynika z trwałego stanu „kupione".
- Kierunki referencji (bez cykli): `shoppinglist → mealplan → recipe → ingredient`, `shoppinglist → ingredient`, wszystkie moduły → `user`.
- Plan tygodniowy dotyczy konkretnego tygodnia kalendarzowego (historia planów, planowanie przyszłego tygodnia).
- Odrzucona alternatywa: plan tygodniowy jako szablon bez dat – brak historii, lista zakupów nie jest przypisana do konkretnego tygodnia.
- Odrzucona alternatywa: status „oficjalny" wyliczany z roli autora (publiczny + autor ADMIN) – przepis zmieniałby status po utracie roli przez autora, admin nie mógłby dodać
  zwykłego publicznego przepisu.
- Odrzucona alternatywa: pokazywanie e-maila (lub jego fragmentu) jako autora przepisu – wyciek danych osobowych.

### Docker

- Na start: tylko backend (Spring Boot) + baza danych (PostgreSQL) w prostym `docker-compose`, do lokalnego developmentu.
- Reverse proxy (np. Nginx) i osobny kontener na frontend (Angular) – świadomie odłożone na przyszłość, do etapu faktycznego wdrażania/hostingu aplikacji.

### Kolejność budowy backendu

Ustalona kolejność (zgodna z naturalnymi zależnościami między modułami):

1. Użytkownicy i autentykacja (rejestracja, logowanie, role USER/ADMIN)
2. Słownik składników + integracja z USDA FoodData Central
3. Przepisy (CRUD, widoczność `PRIVATE`/`PUBLIC`, przeliczanie wartości odżywczych na podstawie składników i base_servings)
4. Plan tygodniowy (dni + posiłki, struktura sztywna w UI / elastyczna w modelu danych)
5. Generowanie listy zakupów (agregacja składników z planu tygodnia, odznaczanie kupionych pozycji)

## 7. Historia zmian

- v0.1 – utworzenie dokumentu na podstawie wstępnego opisu pomysłu.
- v0.2 – ustalenia dot. ról/widoczności przepisów, modelu porcji i przeliczania składników, decyzja o integracji API składników już w MVP.
- v0.3 – decyzja o braku moderacji publicznych przepisów, admin może dodawać też przepisy prywatne, wybór USDA FoodData Central jako API składników, zakres ograniczony do
  generycznych składników.
- v0.4 – zakres wartości odżywczych ograniczony do 4 podstawowych, plan tygodniowy na MVP „sztywny" w UI ale elastyczny w modelu danych (per-dzień lista posiłków), cele dzienne
  (kcal/makra) odłożone na przyszłość.
- v0.5 – ustalenia dot. listy zakupów: agregacja składników, jednostki g/ml/szt na MVP, mechanizm odznaczania kupionych pozycji z trwałym stanem w backendzie.
- v0.6 – zakres Dockera na start (tylko backend + baza), reverse proxy/frontend w kontenerze odłożone na przyszłość, ustalona kolejność budowy modułów backendu.
- v0.7 – domknięcie planu ogólnego: uporządkowanie dokumentu, przeniesienie architektury/modelu encji do zakresu kolejnej sesji, zidentyfikowanie tematu dopasowywania składników do
  USDA FDC jako punktu startowego następnej rozmowy.
- v0.8 – wydzielenie backlogu (zadania MVP, pomysły „na przyszłość”, priorytety MVP/Next/Later) do osobnego pliku `docs/backlog.md`.
- v0.9 – decyzja o architekturze backendu: pakiety feature-based (płasko w module), zależności bez cykli, referencje między modułami przez ID.
- v0.10 – decyzja o uwierzytelnianiu: sesja + cookie z CSRF, logowanie przez endpoint JSON, rejestracja bez weryfikacji e-maila na MVP; JWT i OAuth2 (Google) odłożone jako
  ćwiczenia.
- v0.11 – decyzje o bazie i testach: migracje Flyway + `ddl-auto=validate`, sekrety ze zmiennych środowiskowych, baza w dev przez `spring-boot-docker-compose`, piramida testów
  z Testcontainers.
- v0.12 – decyzja o identyfikatorach: hybryda – wewnętrzny `Long` (PK, FK, referencje między modułami) + publiczny UUID v7 w kolumnie `uuid` dla encji adresowanych z API.
- v0.13 – decyzja 2a: lokalny słownik składników zasilany jednorazowym importem z USDA (ponowny import na żądanie admina), wyselekcjonowana lista składników z ręcznym
  mapowaniem polskich nazw na `fdcId`.
- v0.14 – węglowodany w definicji UE (bez błonnika, błonnik przechowywany), kalorie z USDA bez przeliczania; brakujące składniki na MVP dodaje admin.
- v0.15 – jednostki i przeliczanie: przeliczniki per składnik (waga sztuki, gęstość, jednostka domyślna), agregacja listy zakupów po przeliczeniu na gramy, sztuki zaokrąglane
  w górę na liście zakupów.
- v0.16 – szkic modelu danych: encje per moduł, relacje i kierunki referencji; plan tygodniowy dla tygodnia kalendarzowego, `displayName` jako publiczna informacja o autorze,
  flaga `official` ustawiana przez admina, lista zakupów jako snapshot.
- v0.17 – wyłączenie Open Session In View (`spring.jpa.open-in-view: false`).
- v0.18 – porządki: usunięcie nieaktualnych znaczników „do doprecyzowania” / „otwarte pytania” w sekcjach 2–5, odnośniki do decyzji z sekcji 6, ujednolicenie widoczności przepisu do `PRIVATE`/`PUBLIC`, poprawa numeracji sekcji.
- v0.19 – moduł 1: `displayName` unikalny (bez rozróżniania wielkości liter) i niezmienny, pierwszy admin tworzony przy starcie ze zmiennych środowiskowych, błędy API
  w formacie `ProblemDetail` z kodem błędu.
- v0.20 – dopuszczenie Lomboka (z ograniczeniami na encjach).
- v0.21 – wyjątki domenowe bez zależności od HTTP: bazowy wyjątek w `common`, mapowanie na `ProblemDetail` w jednym `@RestControllerAdvice`.
- v0.22 – zmiana nazwy `displayName` → `username` (w kodzie, bazie i planie; znaczenie bez zmian – publiczny nick, logowanie e-mailem).
- v0.23 – jeden wyjątek `DomainException` z `ErrorCode` (kod niesie rodzaj błędu i domyślny komunikat) zamiast podklas wyjątku na każdy błąd.
- v0.24 – nazwa pola z kodem błędu w `ProblemDetail`: `errorCode` (zamiast `code`).
- v0.25 – stały angielski język komunikatów API (locale `en`, resolver `fixed`).
- v0.26 – polityka haseł: min. 12 znaków, maks. 72 bajty (bcrypt), bez reguł składu i ograniczania znaków (NIST SP 800-63B).
- v0.27 – moduł 1: endpoint `/api/users/me`, odpowiedź logowania i wylogowania, flagi cookie sesyjnego (`Secure` zawsze, `SameSite=Lax`).
- v0.28 – nowy token CSRF wysyłany w odpowiedzi logowania i wylogowania (bez ponownego wołania `/api/auth/csrf` przez frontend).
