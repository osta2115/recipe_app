# Backlog – recipe-app

Lista zadań i pomysłów z priorytetem. Decyzje i zakres opisuje `docs/plan.md`; tutaj jest *co dalej* i *w jakiej kolejności*.

Priorytety: **MVP** (bez tego aplikacja nie spełnia celu) · **Next** (zaraz po MVP) · **Later** (pomysł bez terminu).
Status: `todo` · `in progress` · `done` · `dropped`.

## MVP

Kolejność zgodna z „Kolejnością budowy backendu” z planu.

| # | Zadanie | Status | Uwagi |
|---|---------|--------|-------|
| 0.1 | Architektura backendu – struktura pakietów/warstw (warstwowa vs feature-based) | todo | otwarte pytanie z planu (sekcja 5) |
| 0.2 | Model encji / danych (User, Recipe, Ingredient, WeeklyPlan, DayPlan, Meal, ShoppingList, ShoppingListItem…) | todo | otwarte pytanie z planu (sekcja 5) |
| 0.3 | `docker-compose`: backend + PostgreSQL do lokalnego developmentu | todo | |
| 1 | Użytkownicy i autentykacja: rejestracja, logowanie, role `USER`/`ADMIN` | todo | |
| 2a | Decyzja: powiązanie składnika z USDA FDC (lokalna zsynchronizowana lista vs zapytania na żywo) | todo | otwarte pytanie z planu (sekcja 5), blokuje 2b i agregację listy zakupów |
| 2b | Słownik składników + integracja z USDA FoodData Central | todo | |
| 3 | Przepisy: CRUD, widoczność `PRIVATE`/`GLOBAL`, wartości odżywcze z gramatury i `base_servings`, przeliczanie porcji | todo | |
| 4 | Plan tygodniowy: dni + posiłki (sztywna struktura w UI, per-dzień w modelu) | todo | |
| 5 | Lista zakupów: agregacja składników z planu tygodnia, jednostki g/ml/szt, trwałe odznaczanie „kupione” | todo | |

## Next

| Zadanie | Status | Uwagi |
|---------|--------|-------|
| Cele dzienne (kcal/makra) i porównanie z planem tygodniowym | todo | potwierdzone jako pożądane, poza MVP |
| Frontend w Angularze | todo | |

## Later

| Zadanie | Status | Uwagi |
|---------|--------|-------|
| Produkty markowe/sklepowe (nie tylko generyczne składniki) | todo | |
| Rozszerzenie wartości odżywczych: błonnik, cukry, sód, witaminy | todo | |
| Elastyczny plan tygodniowy w UI (różna liczba posiłków w różne dni) | todo | model danych już to wspiera |
| Lista zakupów: przełączanie widoku „zsumowany” / „per przepis” | todo | |
| Jednostki kuchenne (łyżka, szklanka) i konwersja jednostek | todo | |
| Funkcje dostępne tylko dla `ADMIN` | todo | jeszcze niesprecyzowane |
| Reverse proxy (Nginx) i kontener frontendu – etap wdrażania/hostingu | todo | |
