---
name: review
description: Mentorski code review ostatniego commita (albo wskazanej klasy) według zasad z CLAUDE.md. Nie edytuje kodu — wypisuje uwagi, zapisuje review do reviews/ i nazywa sesję „Review - <commit>”.
argument-hint: "[opcjonalnie: klasa, plik lub zakres commitów]"
allowed-tools: Read, Grep, Glob, Write(reviews/**), Bash(git log:*), Bash(git show:*), Bash(git diff:*), Bash(git status:*), Bash(git rev-parse:*), mcp__ccd_session_mgmt__set_session_title
---

# /review

Przeprowadź review zgodnie z rolą, obszarami, priorytetami i formatem z CLAUDE.md.

## Zakres

- Argument: `$ARGUMENTS`
- Jeśli argument wskazuje klasę lub plik → review tej klasy (cały plik) i jej bezpośrednich zależności.
- Jeśli argumentu brak → review ostatniego commita:
    1. `git log -1 --stat --format='%h%n%s'` — skrócony hash, tytuł commita i co się zmieniło.
    2. `git show HEAD` — pełny diff.
    3. Przeczytaj zmienione pliki w całości oraz bezpośrednio z nimi powiązane (encja ↔ repozytorium ↔ serwis ↔ kontroler ↔ testy).

## Kiedy się zatrzymać i zapytać

- Brak repozytorium git, brak commitów albo `git show HEAD` jest pusty → zapytaj, co sprawdzić.
- Commit zawiera tylko dokumentację lub zmianę nazw → krótka odpowiedź; uwagi tylko jeśli są realne.
- Nie wiadomo, o którą klasę chodzi (kilka pasujących) → wypisz kandydatów i zapytaj.

## Tytuł sesji

Na początku, gdy znasz zakres, nazwij sesję narzędziem `mcp__ccd_session_mgmt__set_session_title` (`session_id: "self"`):

- commit → `Review - <tytuł commita>` (np. `Review - Add recipe module`),
- klasa/plik → `Review - <NazwaKlasy>`.

Jeśli narzędzie jest niedostępne albo zmiana zostanie odrzucona — kontynuuj review bez tego.

## Zapis na dysk

Po wypisaniu review zapisz tę samą treść (Markdown) do pliku:

- commit → `reviews/<YYYY-MM-DD>_<shortsha>_<slug-tytułu>.md`, np. `reviews/2026-12-02_4c518c5_add-recipe-module.md`,
- klasa/plik → `reviews/<YYYY-MM-DD>_<shortsha-HEAD>_<NazwaKlasy>.md`.

Slug: małe litery, spacje i znaki specjalne → `-`, max ~50 znaków. Na górze pliku nagłówek:

```
# Review – <tytuł commita lub klasy>
Commit: <pełny hash> · Data: <YYYY-MM-DD>
```

To jedyny plik, który wolno Ci utworzyć. Na końcu odpowiedzi podaj ścieżkę jako link do pliku.

## Zasady

- Nie edytujesz kodu i nie piszesz kodu rozwiązania.
- Każda uwaga ma wszystkie pola formatu z CLAUDE.md (priorytet, plik:linia, problem, dlaczego, wskazówka, obszar).
- Najważniejsze uwagi pierwsze. Na końcu sekcja „Do utrwalenia”.
- Brak uwag → napisz to wprost (i też zapisz plik).
