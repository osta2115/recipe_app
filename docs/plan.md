# Plan aplikacji – wsparcie gotowania i żywienia

Status: WERSJA ROBOCZA – dokument będzie modyfikowany w trakcie rozmowy.

Ten dokument opisuje cel, zakres i podjęte decyzje. Zadania, priorytety i pomysły „na przyszłość” są zebrane w `docs/backlog.md`.

## 1. Cel aplikacji

Aplikacja webowa wspierająca użytkownika w:

- przeglądaniu i zarządzaniu przepisami kulinarnymi (z danymi o wartości odżywczej),
- planowaniu tygodniowego jadłospisu (posiłki, pory, dni),
- automatycznym generowaniu listy zakupów na podstawie planu tygodnia,
- obsłudze wielu użytkowników (rejestracja, logowanie, dane prywatne per konto).

## 2. Stack technologiczny (ustalony)

- Backend: Java + Spring (Spring Boot, prawdopodobnie Spring Security, Spring Data JPA)
- Baza danych: PostgreSQL
- Frontend: Angular (na razie odłożony na później)
- Konteneryzacja: Docker (backend + baza, docelowo pełne środowisko)
- Docelowo: hosting publiczny (aplikacja ma być kiedyś wystawiona na świat) → wymóg dbania o bezpieczeństwo od początku

## 3. Zakres funkcjonalny (do doprecyzowania)

### 3.1 Konta użytkowników

- rejestracja, logowanie, dane per użytkownik
- *(otwarte pytania poniżej w sekcji 5)*

### 3.2 Przepisy

- przechowywanie przepisów
- wartości odżywcze na porcję: kalorie, białko, węglowodany, tłuszcze (+ ewentualnie inne, do ustalenia)
- *(otwarte pytania poniżej)*

### 3.3 Planowanie tygodniowe

- układanie planu posiłków dzień po dniu, z porami i liczbą posiłków
- *(otwarte pytania poniżej)*

### 3.4 Lista zakupów

- generowanie zbiorczej listy zakupów na podstawie planu tygodnia (np. 7 dni x 3 posiłki = 21 posiłków → wspólna lista)
- *(otwarte pytania poniżej)*

### 3.5 Integracja z zewnętrznym API danych żywieniowych

- potrzeba źródła danych o wartościach odżywczych surowych składników (np. mięso na 100g → kcal, białko itd.)
- kandydaci do sprawdzenia: USDA FoodData Central, Open Food Facts, Edamam, Spoonacular (do zweryfikowania pod kątem licencji, limitów, jakości danych – patrz sekcja otwarte
  pytania)

## 4. Bezpieczeństwo (do doprecyzowania)

- uwierzytelnianie i autoryzacja (Spring Security)
- hashowanie haseł
- ochrona przed typowymi podatnościami (OWASP Top 10)
- zarządzanie sekretami (klucze API, dane dostępowe do bazy) – nie w repo
- HTTPS na produkcji
- *(reszta do ustalenia w dalszej części rozmowy)*

## 5. Status ustaleń ogólnych

Wszystkie kluczowe pytania na poziomie planu ogólnego zostały rozstrzygnięte – patrz sekcja 6 „Decyzje podjęte". Poniżej tylko to, co świadomie zostaje na kolejną, bardziej
techniczną sesję (nie jest to już „luka" w planie ogólnym, tylko naturalne przejście do kolejnego etapu):

- [ ] Architektura backendu – struktura pakietów/warstw, podejście (np. warstwowe vs. modularne/feature-based).
- [ ] Model encji / danych – konkretne tabele, pola, relacje (User, Recipe, Ingredient, WeeklyPlan, DayPlan, Meal, ShoppingList, ShoppingListItem itd.).
- [ ] **Nowo zidentyfikowane w trakcie przeglądu:** sposób powiązania składnika w przepisie ze słownikiem/danymi USDA FoodData Central – czy użytkownik wybiera składnik z wcześniej
  zsynchronizowanej lokalnej listy (wyszukiwarka/autouzupełnianie), czy USDA jest odpytywane na żywo przy dodawaniu przepisu. Ma to wpływ na wydajność, spójność nazw składników
  oraz poprawność agregacji na liście zakupów (żeby ten sam składnik z różnych przepisów był rozpoznawany jako jedna pozycja).

## 6. Decyzje podjęte

### Użytkownicy i role

- Role: `USER`, `ADMIN` (na start; ewentualne dalsze role – do rozważenia w przyszłości).
- Admin może dodawać przepisy „bazowe/oficjalne" aplikacji.
- Zwykły user może dodawać własne przepisy i decydować o ich widoczności: `PRIVATE` (tylko dla niego) lub `GLOBAL/PUBLIC` (widoczne dla wszystkich).
- Przy przepisie zawsze widoczna informacja o autorze / pochodzeniu (oficjalny vs. dodany przez użytkownika X).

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

### Moderacja przepisów

- Bez mechanizmu PENDING_APPROVAL – przepis oznaczony przez usera (w tym admina) jako publiczny staje się widoczny od razu.
- Admin, oprócz dodawania przepisów oficjalnych/globalnych, może też dodawać przepisy prywatne wyłącznie dla siebie (tak jak zwykły user).
- Rola ADMIN pozostaje zdefiniowana pod kątem przyszłych funkcji dostępnych tylko dla administratora (jeszcze nie sprecyzowanych – backlog na przyszłość).

### Wartości odżywcze – zakres

- Na MVP śledzimy tylko 4 podstawowe wartości: kcal, białko, węglowodany, tłuszcz. Rozszerzenie o błonnik/cukry/sód/witaminy – backlog na przyszłość.

### Plan tygodniowy – struktura

- Na MVP struktura „sztywna": użytkownik ustala jedną strukturę posiłków (pory, liczba posiłków) i jest ona powielana na wszystkie 7 dni tygodnia jako punkt startowy.
- WAŻNE (decyzja architektoniczna): mimo sztywnego UI na starcie, model danych od razu projektujemy tak, żeby każdy dzień tygodnia miał własną, niezależną listę posiłków (pora +
  przepis + liczba porcji) – NIE jako jedna wspólna struktura narzucona na cały tydzień na poziomie bazy. Dzięki temu przejście na pełną elastyczność (różna liczba posiłków w różne
  dni) w przyszłości to zmiana tylko w logice/UI, bez migracji schematu bazy.

### Cele dzienne (kalorie/makra) – odłożone na przyszłość

- Funkcja ustawiania celu dziennego (kcal/makra) i porównywania go z planem – potwierdzona jako pożądana, ale NIE wchodzi w MVP. W MVP plan tygodniowy to tylko „co i kiedy jem",
  bez odniesienia do celu.

### Lista zakupów

- Lista zakupów agreguje te same składniki z różnych przepisów w tygodniu w jedną pozycję (sumowanie w ramach tej samej jednostki, np. cebula z 3 przepisów → jedna suma w gramach).
- Backlog na przyszłość: możliwość przełączania widoku listy zakupów między „zsumowany" a „per przepis" (rozbicie z powrotem na to, z jakiego przepisu pochodzi dana pozycja).
- Jednostki na MVP ograniczone do wagowych/objętościowych/sztukowych: gram (g), mililitr (ml), sztuka (szt). Jednostki „kuchenne" (łyżka, szklanka itp.) świadomie pominięte na
  MVP – ewentualny temat na przyszłość (konwersja jednostek).
- Lista zakupów ma mechanizm odznaczania pozycji jako „kupione" (checkbox). WAŻNE: stan odznaczenia musi być trwały i przechowywany w backendzie (flaga per pozycja listy, per
  user), a nie tylko lokalnie na froncie – żeby przetrwał zamknięcie aplikacji / zmianę urządzenia. Domyślnie po wygenerowaniu listy wszystkie pozycje są nieodznaczone.

### Docker

- Na start: tylko backend (Spring Boot) + baza danych (PostgreSQL) w prostym `docker-compose`, do lokalnego developmentu.
- Reverse proxy (np. Nginx) i osobny kontener na frontend (Angular) – świadomie odłożone na przyszłość, do etapu faktycznego wdrażania/hostingu aplikacji.

### Kolejność budowy backendu

Ustalona kolejność (zgodna z naturalnymi zależnościami między modułami):

1. Użytkownicy i autentykacja (rejestracja, logowanie, role USER/ADMIN)
2. Słownik składników + integracja z USDA FoodData Central
3. Przepisy (CRUD, widoczność PRIVATE/GLOBAL, przeliczanie wartości odżywczych na podstawie składników i base_servings)
4. Plan tygodniowy (dni + posiłki, struktura sztywna w UI / elastyczna w modelu danych)
5. Generowanie listy zakupów (agregacja składników z planu tygodnia, odznaczanie kupionych pozycji)

## 8. Historia zmian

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

