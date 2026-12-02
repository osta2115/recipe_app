---
name: notes
description: Dopisywanie notatek do nauki w docs/notes.md. Użyj, gdy autor prosi „dodaj do notatek”, „zapisz to w notatkach” itp. Proponuje treść i sekcję, zapisuje dopiero po akceptacji.
argument-hint: "[opcjonalnie: temat, np. „to o Ryuku” albo „pułapka z wersjami Flywaya”]"
allowed-tools: Read, Grep, Glob, Edit(docs/notes.md), Write(docs/notes.md)
---

# /notes — notatki do nauki

## Cel

`docs/notes.md` to osobiste notatki autora do nauki: jak coś działa, pułapki, na które trafił, nieoczywista konfiguracja. Ma być krótko i bez śmieci — o tym, co tam trafia, **decyduje autor**.
Mów po polsku, zwięźle. Skróty rozwijaj przy pierwszym użyciu, np. „BOM (Bill of Materials)”.

Temat od użytkownika: `$ARGUMENTS` (brak → weź to, co było omawiane ostatnio w rozmowie; jeśli niejasne — zapytaj, co zapisać).

## Kiedy

- **Na prośbę autora** („dodaj do notatek”, „zapisz to”) — przygotuj propozycję wpisu.
- **Z własnej inicjatywy** — gdy w rozmowie padło wyjaśnienie, które uważasz za warte zapamiętania, **zapytaj** jednym zdaniem na końcu odpowiedzi, czy dopisać (i co konkretnie). Nie pytaj przy każdej drobnostce; maksymalnie raz na temat.
- Nie dopisuj niczego bez wyraźnej zgody autora („tak / dodaj / zapisz”).

## Co się nadaje, a co nie

Nadaje się: mechanizm działania („jak to działa pod spodem”), pułapka z objawem i przyczyną, nieoczywista zasada (np. „nie podawaj wersji zależności zarządzanych przez BOM”).

Nie nadaje się:
- decyzje projektowe → `docs/plan.md` (skill `/plan-app`),
- zadania i pomysły → `docs/backlog.md`,
- rzeczy oczywiste, jednorazowe lub łatwe do wygooglania w 10 sekund.

Usunięcie wpisu przez autora odrzuca **ten konkretny wpis**, nie cały temat. Nie proponuj ponownie tej samej treści, ale nowe, konkretne zagadnienie z tej samej dziedziny (np. JPA/Hibernate) jak najbardziej możesz zaproponować.

## Sposób pracy

1. Przeczytaj `docs/notes.md`, żeby nie dublować treści i trafić w istniejącą sekcję.
2. Pokaż propozycję: **sekcja** (istniejąca albo nowa) + **treść wpisu** (zwięźle, punktami; przy pułapce: objaw → przyczyna → rozwiązanie).
3. Zapisz dopiero po akceptacji. Autor może skrócić, zmienić albo odrzucić część propozycji — zapisz dokładnie zaakceptowaną wersję.
4. Przy nowej sekcji: dodaj ją do „Spisu treści”, oznacz datą i zadaniem z backlogu, np. `*(2026-12-02, zadanie 0.3a)*`.

## Twarde zasady

- Edytujesz wyłącznie `docs/notes.md`.
- Nie usuwasz ani nie przepisujesz istniejących wpisów bez prośby.
- Zachowaj strukturę i styl pliku (sekcje `##`, separatory `---`, pogrubione hasła).
