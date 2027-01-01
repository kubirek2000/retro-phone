# Retro Phone (Fabric, Minecraft 1.21.11)

**Stan weryfikacji:** projektu nie skompilowano ani nie uruchomiono z Minecraftem, bo środowisko,
w którym powstał, nie miało dostępu do repozytoriów Fabric i Mojang. Składnię Javy sprawdzono, a logikę
Snake, Flappy i kalkulatora przetestowano osobno. Przy pierwszym buildzie mogą wyjść błędy nazw API.

## Wersje
| Składnik | Wersja |
|---|---|
| Minecraft | 1.21.11 |
| Mappings | Yarn 1.21.11+build.4 |
| Fabric Loader | 0.18.1 |
| Fabric API | 0.141.7+1.21.11 |
| Loom / Gradle | 1.14-SNAPSHOT / 9.2.1 |
| Java | 21 |
| voicechat-api | 2.6.0 (opcjonalne w grze) |
| Mod Menu | 17.0.0-beta.2 (opcjonalne w grze) |

## Budowanie
    ./gradlew build          (Windows: gradlew.bat build)
Gotowy plik trafia do `build/libs/`. Można też wrzucić projekt na GitHub: workflow
`.github/workflows/build.yml` zbuduje go i udostępni jar jako artefakt.

Mod musi być zainstalowany na kliencie **i** na serwerze. Do rozmów głosowych potrzebny jest
Simple Voice Chat po obu stronach. Bez niego połączenie działa, ale bez głosu.

## Sterowanie
- **P**: otwiera i zamyka telefon (zastępuje vanillowe Social Interactions na tym klawiszu).
- **Lewy Alt**: przełącza tryb telefonu (widoczny kursor) i tryb gry (kamera i klikanie w świecie).
- W trybie telefonu WASD nadal porusza postacią, o ile nie piszesz tekstu.
- **Esc**: cofnięcie w telefonie; na ekranie głównym działa jak zwykle.
- Snake: strzałki. Flappy: spacja lub klik. Kalkulator: cyfry i klawiatura numeryczna.
- Banner powiadomienia można kliknąć w trybie telefonu.
- Przypisania klawiszy zmienisz w opcjach sterowania (tylko klawisze klawiatury).

## Architektura
- `net/Payloads`: pakiety (`CustomPayload` + `PacketCodec` + `PayloadTypeRegistry`).
- `server/PhoneServer`: walidacja, limity częstotliwości, stan połączeń, timeout 30 s.
- `voice/`: `VoiceBridge` nie importuje SVC; `PhoneVoicechatPlugin` ładuje tylko SVC.
- `client/app`: interfejs `App` i `AppManager`; `client/ui`: rysowanie telefonu.
- `client/input` + `mixin/`: obsługa kursora i klawiatury bez otwierania `Screen`.
- `client/notification`: kolejka, banner, dźwięki, historia (aplikacja Alerts).

## Uwagi dla 1.21.11
- HUD rejestrowany przez `HudElementRegistry` (nie `HudRenderCallback`).
- Kolory tekstu muszą mieć kanał alfa (`0xFFFFFFFF`).
- Zdarzenia wejścia przyjmują `KeyInput`, `CharInput`, `MouseInput`.
- Podgląd 3D ignoruje macierze GUI, dlatego jest rysowany we współrzędnych ekranu.
- To ostatnia wersja z mapowaniami Yarn; przejście na 26.x wymaga Mojang mappings.

## Dodatkowe względem promptu
`CallAnswerC2SPayload` (accept/reject), aplikacja Alerts i testowy kontakt „Echo Bot”.

## Ograniczenia
- Zdjęcia, notatki i SMS-y są zapisywane lokalnie w `config/retrophone/`, wspólnie dla wszystkich światów.
- Po rozmowie gracze są wyrzucani z grupy (`null`); poprzednia grupa głosowa nie jest przywracana.
- SMS do gracza offline nie jest kolejkowany.
