# Retro Phone 4.0 (Fabric, Minecraft 1.21.11)

Mod tylko po stronie klienta. Serwer Minecraft nie potrzebuje niczego. Wszystko robisz w przeglądarce,
na własnym komputerze nie musi nic działać.

**Stan weryfikacji:** przekaźnik i zaproszenia przetestowano dwoma sztucznymi klientami (tryb `--offline`).
Moda **nie skompilowano ani nie uruchomiono** w Minecrafcie. Nie sprawdzono też wdrożenia na Render,
weryfikacji kont Mojang ani mikrofonu.

## 1. Wrzuć projekt na GitHub
1. Załóż konto na github.com, potem „New repository” (może być prywatne).
2. „uploading an existing file” i przeciągnij **zawartość** folderu `retrophone`.
3. Jeśli w repozytorium brakuje folderu `.github` (bywa ukryty), wybierz „Add file → Create new file”,
   jako nazwę wpisz `.github/workflows/build.yml` i wklej treść tego pliku.

## 2. Darmowy przekaźnik na Render
1. render.com, zaloguj się przez GitHub.
2. „New → Web Service”, wybierz repozytorium.
3. Root Directory: `relay`, Language: `Docker`, Instance Type: **Free**.
4. Environment Variables: `RELAY_PASSWORD` = Twoje hasło.
5. Po wdrożeniu dostaniesz adres `cos-tam.onrender.com`. Otwarty w przeglądarce pokazuje `ok`.

Ograniczenia darmowego planu: usługa zasypia po 15 minutach bez ruchu (budzenie trwa około minuty),
ma 750 godzin na miesiąc i limit transferu (sprawdź w panelu; rozmowa dwóch osób to ok. 60 MB na godzinę).
Render może ją w każdej chwili zrestartować; mod sam łączy się ponownie.

## 3. Pobierz mod
Na GitHubie: zakładka „Actions” → ostatni „build” → artefakt `retrophone-jar`. Rozpakuj i włóż jar
(bez `-sources`) do `mods/` razem z Fabric API i Mod Menu. Czerwony build = skopiuj log błędu.

## 4. Ustaw w grze i dodaj znajomych
Mod Menu → Retro Phone: adres `cos-tam.onrender.com` i hasło. Wszyscy wpisują to samo.
W telefonie: **Friends → + Invite friend** → nick. Druga osoba musi być wtedy połączona; klika OK.
Status, SMS-y i połączenia działają tylko między znajomymi (obie strony muszą mieć się na liście).
Lista znajomych jest zapisana u każdego gracza w `config/retrophone/phone.json`.

## Rozmowy wideo
Kamera jest domyślnie **wyłączona**. Przycisk „cam” włącza kamerę przednią (gra przechodzi na widok z przodu,
jak F5), „flip” przełącza na tylną (to, co widzisz). Obraz to środek ekranu gry, ok. 7 klatek na sekundę.
Nie jest wysyłany, gdy masz otwarte menu, czat lub ekwipunek. Napisy widoczne w środku ekranu trafią do obrazu.
Wideo zużywa dużo transferu przekaźnika: szacunkowo do ok. 200 MB na godzinę na każdą nadającą osobę.

## Sterowanie
P: telefon. Lewy Alt: kursor w telefonie / gra. Esc: wstecz. „Echo Bot”: test mikrofonu.

## Bezpieczeństwo
Na Render połączenie jest szyfrowane (`wss://`). Nie ma szyfrowania end-to-end: właściciel przekaźnika
może czytać wiadomości i słyszeć rozmowy. Token konta trafia tylko do Mojang.
Sprawdź regulaminy serwerów, na których grasz.

## Lokalnie (opcjonalnie)
`java relay/Relay.java --password x`, adres w modzie: `ws://127.0.0.1:8080`.
