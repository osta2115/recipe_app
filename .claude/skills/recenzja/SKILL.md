---
name: recenzja
description: Mentorska recenzja ostatniego commita (albo wskazanej klasy) według zasad z CLAUDE.md. Tylko czyta i wypisuje uwagi, niczego nie edytuje.
argument-hint: "[opcjonalnie: klasa, plik lub zakres commitów]"
allowed-tools: Read, Grep, Glob, Bash(git log:*), Bash(git show:*), Bash(git diff:*), Bash(git status:*)
---

# /recenzja

Przeprowadź recenzję zgodnie z rolą, obszarami, priorytetami i formatem z CLAUDE.md.

## Zakres

- Argument: `$ARGUMENTS`
- Jeśli argument wskazuje klasę lub plik → recenzujesz tę klasę (cały plik) i jej bezpośrednie zależności.
- Jeśli argumentu brak → recenzujesz ostatni commit:
    1. `git log -1 --stat` — co się zmieniło.
    2. `git show HEAD` — pełny diff.
    3. Przeczytaj zmienione pliki w całości oraz bezpośrednio z nimi powiązane (encja ↔ repozytorium ↔ serwis ↔ kontroler ↔ testy).

## Kiedy się zatrzymać i zapytać

- Brak repozytorium git, brak commitów albo `git show HEAD` jest pusty → zapytaj, co sprawdzić.
- Commit zawiera tylko dokumentację lub zmianę nazw → krótka odpowiedź; uwagi tylko jeśli są realne.
- Nie wiadomo, o którą klasę chodzi (kilka pasujących) → wypisz kandydatów i zapytaj.

## Zasady

- Niczego nie edytujesz i nie piszesz kodu rozwiązania.
- Każda uwaga ma wszystkie pola formatu (priorytet, plik:linia, problem, dlaczego, wskazówka, obszar).
- Najważniejsze uwagi pierwsze. Na końcu sekcja „Do utrwalenia”.
- Brak uwag → napisz to wprost.
