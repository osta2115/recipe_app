# Backlog – recipe-app

Lista zadań i pomysłów z priorytetem. Decyzje i zakres opisuje `docs/plan.md`; tutaj jest *co dalej* i *w jakiej kolejności*.

Priorytety: **MVP** (bez tego aplikacja nie spełnia celu) · **Next** (zaraz po MVP) · **Later** (pomysł bez terminu).
Status: `todo` · `in progress` · `done` · `dropped`.

## MVP

Kolejność zgodna z „Kolejnością budowy backendu” z planu.

| # | Zadanie | Status | Uwagi |
|---|---------|--------|-------|
| 0.1 | Architektura backendu – struktura pakietów/warstw (warstwowa vs feature-based) | done | feature-based, referencje między modułami przez ID – plan, sekcja 6 |
| 0.2 | Model encji / danych (User, Recipe, Ingredient, WeeklyPlan, DayPlan, Meal, ShoppingList, ShoppingListItem…) | done | szkic – plan, sekcja 6 „Model danych (szkic)”; kolumny w migracjach per moduł |
| 0.3a | Infrastruktura bazy: PostgreSQL w `compose.yaml`, JPA, Flyway (`ddl-auto=validate`), `spring-boot-docker-compose`, Testcontainers | done | bez migracji (pierwsza powstaje w module 1); `open-in-view: false`; zielony `./mvnw verify` |
| 0.3b | Backend w `compose.yaml` pod osobnym profilem compose | todo | do wyboru: obraz z Dockerfile vs Buildpacks (`spring-boot:build-image`); może poczekać do po module 1 |
| 1 | Użytkownicy i autentykacja: rejestracja, logowanie, role `USER`/`ADMIN` | in progress | zrobione: rejestracja, CSRF, polityka haseł, `ProblemDetail` (domena + walidacja). Zostało: (1) `POST /api/auth/login` – `DatabaseUserDetailsService` po e-mailu, zmiana ID sesji i nowy token CSRF po zalogowaniu; (2) błędne dane logowania → 401, jeden komunikat (bez enumeracji kont); (3) 401/403 w `ProblemDetail` – własne `AuthenticationEntryPoint` / `AccessDeniedHandler`; (4) `POST /api/auth/logout` → 204; (5) pierwszy admin przez `ApplicationRunner` ze zmiennych środowiskowych; (6) flagi cookie sesji `HttpOnly`/`Secure`/`SameSite`; (7) `@SpringBootTest` całej ścieżki csrf → rejestracja → logowanie → chroniony endpoint → wylogowanie. (8) `GET /api/users/me`. Decyzje: plan v0.19, v0.26, v0.27 |
| 2a | Decyzja: powiązanie składnika z USDA FDC (lokalna zsynchronizowana lista vs zapytania na żywo) | done | lokalny słownik, import + ponowny import na żądanie admina, wyselekcjonowana lista z ręcznym mapowaniem PL → `fdcId` – plan, sekcja 6 |
| 2b | Słownik składników + integracja z USDA FoodData Central | todo | |
| 3 | Przepisy: CRUD, widoczność `PRIVATE`/`PUBLIC`, wartości odżywcze z gramatury i `base_servings`, przeliczanie porcji | todo | do ustalenia (z modułem 4): co z przepisem użytym w czyimś planie, gdy autor go usunie lub zmieni na `PRIVATE` (blokada / soft delete / posiłek traci przepis) |
| 4 | Plan tygodniowy: dni + posiłki (sztywna struktura w UI, per-dzień w modelu) | todo | tydzień kalendarzowy; do ustalenia: usunięty / ukryty przepis w planie (patrz 3) |
| 5 | Lista zakupów: agregacja składników z planu tygodnia, jednostki g/ml/szt, trwałe odznaczanie „kupione” | todo | do ustalenia: ponowne generowanie listy po zmianie planu – czy zachowywać `checked` dla składników nadal obecnych na liście |

## Next

| Zadanie | Status | Uwagi |
|---------|--------|-------|
| Cele dzienne (kcal/makra) i porównanie z planem tygodniowym | todo | potwierdzone jako pożądane, poza MVP |
| Frontend w Angularze | todo | |
| Weryfikacja e-maila przy rejestracji i reset hasła | todo | wymaga wysyłki maili (SMTP) |
| Research europejskich źródeł danych żywieniowych: CIQUAL (Francja, ANSES) i tabele IŻŻ / NIZP PZH-PIB (Polska) – licencja, dostęp (API / pliki), polskie nazwy, pokrycie polskich produktów | todo | ewentualne uzupełnienie lub alternatywa dla USDA |
| Zgłaszanie brakujących składników przez użytkownika (lista zgłoszeń dla admina) | todo | na MVP brakujące składniki dodaje admin |
| Ochrona logowania przed brute force (rate limiting / blokada po N próbach) | todo | ważne przed publicznym hostingiem |

## Later

| Zadanie | Status | Uwagi |
|---------|--------|-------|
| Produkty markowe/sklepowe (nie tylko generyczne składniki) | todo | |
| Rozszerzenie wartości odżywczych: błonnik, cukry, sód, witaminy | todo | |
| Elastyczny plan tygodniowy w UI (różna liczba posiłków w różne dni) | todo | model danych już to wspiera |
| Lista zakupów: przełączanie widoku „zsumowany” / „per przepis” | todo | |
| Jednostki kuchenne (łyżka, szklanka) i konwersja jednostek | todo | |
| Funkcje dostępne tylko dla `ADMIN` | todo | jeszcze niesprecyzowane |
| Nadawanie / odbieranie roli `ADMIN` przez admina | todo | na MVP jeden admin tworzony przy starcie |
| Zmiana `username` przez użytkownika | todo | na MVP niezmienny; do ustalenia: zwalnianie starego nicku |
| Reverse proxy (Nginx) i kontener frontendu – etap wdrażania/hostingu | todo | `server.forward-headers-strategy` – poprawne `Secure` cookie `XSRF-TOKEN` za proxy z TLS |
| Współdzielony magazyn sesji – Spring Session JDBC lub Redis – etap wdrażania | todo | potrzebne przy >1 instancji; nowa zależność |
| Uwierzytelnianie JWT | todo | ćwiczenie / gdy pojawi się drugi klient (np. mobilny) |
| Logowanie / rejestracja przez Google (OAuth2 / OIDC) | todo | ćwiczenie |
| Sprawdzanie haseł na liście wycieków (np. Have I Been Pwned, k-anonimowość) | todo | zalecenie NIST SP 800-63B; plan v0.26 |
| Prywatne składniki użytkownika (ręcznie wpisane wartości na 100 g) | todo | uwaga: widoczność w publicznych przepisach, jakość danych, agregacja listy zakupów |
| Automatyczne pilnowanie granic modułów (ArchUnit / Spring Modulith) | todo | nowa zależność – wymaga zgody |
