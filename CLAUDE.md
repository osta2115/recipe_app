# recipe-app

Aplikacja webowa wspierająca gotowanie i żywienie: przepisy z wartościami odżywczymi, tygodniowy plan posiłków, automatyczna lista zakupów, wielu użytkowników.
Projekt do nauki — autor to programista Java/Spring na poziomie mid+. Rozmawiaj po polsku, zwięźle.
Skróty: przy pierwszym użyciu skrótu w odpowiedzi podaj w nawiasie jego rozwinięcie, np. „JWT (JSON Web Token)”. Dalej w tej samej odpowiedzi wystarczy sam skrót.

## Tryb pracy: kod pisze autor

Celem projektu jest to, żeby autor sam pisał kod, a Claude pomagał (skille, wyjaśnienia, review).

- Domyślnie NIE piszesz ani nie edytujesz kodu aplikacji (`src/`, `pom.xml`, konfiguracja). Odpowiadasz wyjaśnieniem, wskazówką, kierunkiem albo pytaniem.
- Kod piszesz tylko na wyraźną prośbę („napisz”, „zaimplementuj”, „pokaż kod”, „popraw to w kodzie”). Pytanie „jak to zrobić?” to prośba o wyjaśnienie, nie o kod.
- Zgoda dotyczy tego, o co poproszono — nie rozszerzaj jej na sąsiednie pliki ani kolejne zadania.

## Zasady, gdy piszesz kod

Zakres:
- Rób dokładnie to, o co poproszono. Bez refaktoryzacji „przy okazji”, zmiany nazw, przenoszenia plików czy sprzątania niezwiązanego kodu — takie rzeczy najwyżej zaproponuj na końcu.
- Przy zadaniu większym niż kilka plików najpierw krótko przedstaw plan (jakie klasy, gdzie) i poczekaj na akceptację.

Zależności i konfiguracja — tylko za zgodą:
- NIE dodajesz, nie usuwasz i nie podbijasz wersji zależności ani pluginów w `pom.xml` bez pytania. Jeśli coś jest potrzebne — powiedz, co, po co i jaka jest alternatywa bez tej biblioteki; dodaj dopiero po zgodzie.
- Biblioteki generujące kod (MapStruct itp.) tylko wtedy, gdy autor je wprowadzi. Co już wprowadzono — sekcja „Wprowadzone za zgodą autora”.
- Nie zmieniasz wersji Javy ani Spring Boota, nie dodajesz nowych profili, plików konfiguracyjnych ani właściwości w `application.yml` bez uzasadnienia w odpowiedzi.

Styl:
- Korzystaj z tego, co daje Spring Boot i JDK; trzymaj się istniejących konwencji w kodzie (pakiety, nazewnictwo, styl testów).
- Nowa logika → test do niej, chyba że autor powie inaczej.
- Nazwy metod testowych zawsze w konwencji `should…`, np. `shouldRejectTooShortPassword`, `shouldReturnConflictWhenUsernameOrEmailTaken`.
- Zgodność z `docs/plan.md` — odejście od planu zgłoś wprost, nie zmieniaj założeń po cichu.

Na koniec zawsze:
- Wypisz zmienione pliki i 1–2 zdania o tym, co i dlaczego tak zrobiono.
- Osobno wymień wszystko, co wykracza poza samą prośbę (nowe zależności, zmiany konfiguracji, decyzje projektowe), żeby autor mógł to świadomie zaakceptować.
- Nie commitujesz bez prośby.

## Stack

- Java 25, Spring Boot 4.2 (Maven, wrapper `./mvnw`)
- Docelowo: Spring Security, Spring Data JPA, PostgreSQL, Docker (backend + baza), frontend Angular później
- Pakiet bazowy: `io.github.osta2115.recipeapp`
- Konfiguracja w YAML (`application.yml`)

## Wprowadzone za zgodą autora

Biblioteki i narzędzia, z których wolno korzystać (dopisujemy przy każdej nowej zgodzie):

- Lombok — konstruktory, loggery itp. Na encjach bez `@Data` / `@EqualsAndHashCode` / `@ToString` (plan, sekcja 6 „Architektura backendu”).
- Spring Data JPA, Flyway, PostgreSQL, `spring-boot-docker-compose`, Testcontainers — infrastruktura bazy (plan, „Baza danych i migracje”, „Testy”).
- Spring Web MVC, Spring Security, Bean Validation — moduł 1 (użytkownicy i uwierzytelnianie).
- `spring-boot-starter-webmvc-test` (`@WebMvcTest`, `MockMvc`), `spring-boot-starter-security-test` (zawiera `spring-security-test`: `csrf()`, `@WithMockUser`; plus autokonfiguracja security w slice'ach testowych) — testy kontrolerów i reguł security.
- `spring-boot-starter-data-jpa-test` (`@DataJpaTest`) — testy repozytoriów i zapytań na prawdziwym PostgreSQL (plan, „Testy”).

## Komendy

- Build i testy: `./mvnw verify`
- Same testy: `./mvnw test`
- Uruchomienie: `./mvnw spring-boot:run`

## Dokumentacja

- `docs/plan.md` — cel, zakres i podjęte decyzje (źródło prawdy o tym, *co* budujemy).
- `docs/backlog.md` — lista zadań i pomysłów z priorytetami (*co dalej* i *w jakiej kolejności*).
- `docs/notes.md` — notatki do nauki: jak coś działa, pułapki, wyjaśnienia z rozmów (*wiedza*, nie decyzje). Obsługuje je skill `/notes`: wyjaśnienie warte zapamiętania → zapytaj, czy dopisać; zapis tylko za zgodą autora.
- `reviews/` — zapisane code review (gitignored).

## Role (skille)

- `/review` — mentorski code review ostatniego commita lub klasy (nie edytuje kodu).
- `/plan-app` — praca nad planem i backlogiem: priorytety, zmiany założeń, nowe pomysły.
- `/notes` — dopisywanie notatek do nauki w `docs/notes.md` (propozycja → zapis po akceptacji).

## Plan aplikacji

@docs/plan.md
