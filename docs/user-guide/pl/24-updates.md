## Aktualizacje, Shizuku i root {#updates}

Access Tech Screen Reader pobiera aktualizacje ze strony wydań Access Tech Screen Reader w serwisie GitHub. Opcje aktualizacji znajdziesz na ekranie **Aktualizacje i instalacja**.

Niektóre funkcje wymagają uprawnień, które Android przyznaje tylko przez adb, czyli Android Debug Bridge. Access Tech Screen Reader może je uzyskać za pomocą Shizuku lub przez dostęp root na urządzeniu z rootem. Opcja dotycząca dostępu root jest na ekranie **Shizuku i root**.

### Wydania stabilne i wersje deweloperskie {#updates-channels}

Access Tech Screen Reader jest dostępny w dwóch rodzajach kompilacji.

- Wydania stabilne mają numer wersji, np. Access Tech Screen Reader 0.6.0. Są dostępne na [stronie wydań Access Tech Screen Reader](https://github.com/prasanththonikkuzhiyil-png/access-tech-hub/releases).
- Wersje deweloperskie powstają po każdej zmianie w Access Tech Screen Reader. Zmiany trafiają do nich wcześniej, a kompilacje przechodzą mniej testów.

Numer kompilacji rośnie po każdej zmianie. Wybierz **Aktualizacje i instalacja** > **Sprawdź aktualizacje**, aby sprawdzić numer zainstalowanej wersji i kompilacji, np. „Wersja 0.6.1, kompilacja 1234”.

Domyślnie Access Tech Screen Reader proponuje tylko wydania stabilne. Aby pobierać również kompilacje deweloperskie, włącz **Aktualizacje i instalacja** > **Wersje deweloperskie**. Od tej pory Access Tech Screen Reader proponuje najnowszą dostępną kompilację, stabilną lub deweloperską, i sprawdza aktualizacje mniej więcej co godzinę zamiast raz na dobę.

### Sprawdź dostępność aktualizacji {#updates-check}

1. Otwórz **Aktualizacje i instalacja**.
2. Wybierz **Sprawdź aktualizacje**.

Najpierw pojawi się komunikat „Sprawdzanie aktualizacji”, a potem jeden z poniższych wyników.

- „Access Tech Screen Reader jest aktualny”.
- Okno z numerem dostępnej kompilacji i opisem zmian. W przypadku wydania stabilnego są to informacje o wydaniu, a w przypadku wersji deweloperskiej zmiany od zainstalowanej kompilacji. Wybierz **Zainstaluj**, aby ją zainstalować, lub **Anuluj**.
- „Nie udało się sprawdzić aktualizacji”. Ten komunikat pojawia się, gdy nie można połączyć się z GitHubem. Spróbuj ponownie później.

Jeśli właśnie trwa publikowanie nowej kompilacji deweloperskiej, Access Tech Screen Reader czeka i ponawia sprawdzanie przez maksymalnie minutę.

### Automatyczne sprawdzanie aktualizacji {#updates-automatic}

Opcja **Aktualizacje i instalacja** > **Automatycznie sprawdzaj aktualizacje** jest domyślnie włączona. Access Tech Screen Reader sprawdza dostępność nowej kompilacji 30 sekund od uruchomienia, a potem raz na dobę. Po włączeniu opcji **Wersje deweloperskie** sprawdza co godzinę. O nowej kompilacji informuje powiadomienie **Dostępna aktualizacja Access Tech Screen Reader** z opisem zmian. Każda kompilacja jest ogłaszana raz.

Aby powiadomienie się pojawiło, Access Tech Screen Reader musi mieć uprawnienie do wyświetlania powiadomień. Jeśli powiadomienia dla Access Tech Screen Reader są wyłączone, informacja o kompilacji pojawi się po ich włączeniu.

Jeśli wolisz samodzielnie sprawdzać aktualizacje, wyłącz **Automatycznie sprawdzaj aktualizacje** i używaj opcji **Sprawdź aktualizacje**.

### Zainstaluj aktualizację {#updates-install}

1. Stuknij powiadomienie **Dostępna aktualizacja Access Tech Screen Reader** albo wybierz **Zainstaluj** w oknie otwartym przez **Sprawdź aktualizacje**.
2. Przy pierwszej aktualizacji Android otworzy ustawienie zezwalające Access Tech Screen Reader na instalowanie aplikacji. Usłyszysz „Zezwól Access Tech Screen Reader na instalowanie aplikacji, a następnie ponów aktualizację”. Włącz zezwolenie, wróć i powtórz pierwszy krok.
3. Access Tech Screen Reader pokaże „Pobieranie aktualizacji” oraz powiadomienie o postępie. Zobaczysz procent ukończenia, a po kilku sekundach także przybliżony pozostały czas, np. „40%, pozostała 1 minuta i 20 sekund”.
4. Po pobraniu otworzy się systemowe okno instalacji. Wybierz **Zaktualizuj** lub **Zainstaluj**.

Access Tech Screen Reader uruchomi się ponownie w nowej wersji, z dotychczasowymi ustawieniami. Jeśli okno instalacji się nie otworzy, np. gdy ekran zgaśnie podczas pobierania, stuknij powiadomienie **Pobrano aktualizację Access Tech Screen Reader**. Powiadomienie znika po dziesięciu minutach.

Access Tech Screen Reader instaluje tylko własne kompilacje podpisane kluczem Access Tech Screen Reader. Jeśli pobrano inny plik, pojawi się komunikat „Pobrany plik nie jest kompilacją tej aplikacji, więc nie został zainstalowany”. Po utracie połączenia Access Tech Screen Reader do pięciu razy próbuje wznowić pobieranie od miejsca, w którym zostało przerwane. Jeśli mimo ponowień pobieranie się nie powiedzie, usłyszysz „Nie udało się pobrać aktualizacji”. Ponowne uruchomienie instalacji tej samej kompilacji przed ponownym uruchomieniem Access Tech Screen Reader wznawia pobieranie.

Samodzielnie zbudowana wersja Access Tech Screen Reader ma inny podpis. Jeśli chcesz zamienić ją na wydanie Access Tech Screen Reader lub odwrotnie, najpierw odinstaluj dotychczasową wersję, a potem zainstaluj wybraną.

O aktualizacjach na zegarku przeczytasz w [](#devices-watch-updates).

### Pokaż Access Tech Screen Reader jako aplikację z Google Play {#updates-play-installer}

Niektóre aplikacje, np. bankowe, wyłączają usługi ułatwień dostępu, jeżeli Android wskazuje dla nich źródło instalacji inne niż Google Play. Opcja **Aktualizacje i instalacja** > **Zgłaszaj Google Play jako źródło instalacji** powoduje, że Android zapisuje Google Play jako instalator Access Tech Screen Reader. Dzięki temu te aplikacje mogą pozostawić Access Tech Screen Reader włączony. Opcja jest domyślnie wyłączona i wymaga Shizuku lub dostępu root.

Po włączeniu tej opcji Access Tech Screen Reader ponownie instaluje swój pakiet APK przez Shizuku, wskazując Google Play jako instalator. W trakcie instalacji Access Tech Screen Reader uruchamia się ponownie, więc mowa na chwilę się zatrzymuje. Aplikacja i ustawienia zostają takie same. Zmienia się informacja o instalatorze udostępniana innym aplikacjom. Aplikacja może ustalić w inny sposób, skąd faktycznie zainstalowano Access Tech Screen Reader.

Przy włączonej opcji aktualizacje działają następująco.

- Access Tech Screen Reader instaluje aktualizacje przez Shizuku, aby Google Play pozostał zapisany jako instalator. Jeśli się to nie uda, aktualizacja odbywa się przez systemowe okno instalacji.
- Jeśli Android zapisze inny instalator, np. po aktualizacji bez uruchomionego Shizuku, Access Tech Screen Reader ponownie zapisze Google Play po uzyskaniu dostępu do Shizuku. Do tego czasu przy opcji zobaczysz „Włączone, ale Google Play nie jest jeszcze zarejestrowany jako instalator. Access Tech Screen Reader ustawia to, gdy Shizuku jest dostępne.”.

Po wyłączeniu opcji Access Tech Screen Reader przywraca nazwę poprzedniego instalatora.

Jeśli zmiana instalatora z aplikacji jest niedostępna, użyj czynności **Skopiuj polecenie**. Skopiuje polecenie adb wykonujące tę samą operację. Uruchom je na komputerze z folderu, w którym znajduje się plik `AccessTechScreenReader.apk`.

```
adb install -r -i com.android.vending sandfly.apk
```

Aby przywrócić zwykły zapis instalacji, uruchom `adb install -r sandfly.apk`.

### Shizuku {#updates-shizuku}

[Shizuku](https://shizuku.rikka.app) uruchamia polecenia innych aplikacji z uprawnieniami adb. Gdy Shizuku działa i ma dostęp do niego Access Tech Screen Reader, Access Tech Screen Reader może otrzymać uprawnienia przyznawane tylko przez adb i wykonać polecenia dostępne w adb. Potrzebujesz Shizuku w wersji 11 lub nowszej.

#### Skonfiguruj Shizuku {#updates-shizuku-setup}

1. Zainstaluj Shizuku i uruchom je zgodnie z instrukcjami w tej aplikacji. Na Androidzie 11 i nowszym możesz je uruchomić przez debugowanie bezprzewodowe, bez komputera. Na urządzeniu z rootem możesz też użyć dostępu root.
2. Włącz Access Tech Screen Reader. Jeśli jest już włączony, wyłącz go i włącz ponownie.
3. Gdy Access Tech Screen Reader uruchomi się przy działającym Shizuku, pojawi się okno wyboru uprawnień. Zezwól Access Tech Screen Reader na dostęp.

Access Tech Screen Reader samoczynnie wyświetla prośbę o dostęp do Shizuku tylko raz. Później prośba pojawia się przy włączaniu funkcji, która potrzebuje dostępu. Jeśli wybierzesz odmowę bez ponownego wyświetlania pytania, zmień uprawnienie Access Tech Screen Reader w aplikacji Shizuku.

Shizuku uruchomione przez debugowanie bezprzewodowe lub adb zatrzymuje się przy ponownym uruchomieniu urządzenia. Uruchom je wtedy ponownie w aplikacji Shizuku.

#### Funkcje korzystające z Shizuku lub roota {#updates-shizuku-features}

Bez Shizuku lub dostępu root poniższe funkcje są niedostępne albo działają w ograniczonym zakresie.

- **Dotyk** > **Przywracaj działanie czytania dotykiem** jest domyślnie włączone. Potrzebuje uprawnienia DUMP, aby wznowić czytanie dotykiem, gdy Android pozostawi dotknięcie w stanie aktywnym. Bez uprawnienia Access Tech Screen Reader tylko informuje, że czytanie dotykiem mogło się zablokować. Zobacz [](#touch).
- **Wyjście audio** > **Włączaj tryb głośnomówiący po odsunięciu telefonu od ucha** wymaga uprawnienia do zarządzania połączeniami. Działa od Androida 12. Zobacz [](#sound).
- **Wyjście audio** > **Przywracaj prawidłowe wyjście dźwięku dostępności po rozmowach** działa przez Shizuku lub dostęp root, od Androida 13. Zobacz [](#sound).
- **Przyciski głośności** > **Skróty klawiszy głośności przy wygaszonym ekranie** działają wyłącznie przez Shizuku. Zobacz [](#buttons).
- **Przegląd Access Tech Screen Reader** > **Używaj przeglądu Access Tech Screen Reader** odczytuje i otwiera ostatnie aplikacje z pomocą Shizuku lub dostępu root. Bez nich otwiera się systemowy przegląd. Shizuku lub roota wymagają też Alt+Tab, otwieranie aplikacji na podzielonym ekranie oraz polecenia **Wcześniej używana aplikacja** i **Później używana aplikacja**. Zobacz [](#display).
- Panel szybkich ustawień Access Tech Screen Reader korzysta z Shizuku lub roota do obsługi m.in. Wi-Fi, Bluetooth, danych komórkowych i trybu samolotowego. Dotyczy to też jasności, automatycznego obracania, podświetlenia nocnego, dodatkowego przyciemnienia, kolorów i rozmiaru elementów na ekranie. Bez tych uprawnień niektóre przełączniki otwierają odpowiednie ustawienia Androida. Zobacz [](#display).
- Jeśli w historii schowka włączysz **Dodawaj tekst kopiowany w innych aplikacjach**, dołączenie tekstu skopiowanego poza Access Tech Screen Reader wymaga Shizuku lub roota. Zobacz [](#typing).
- Gboard odtwarza własne sygnały klawiszy, np. z opcji **Wibracja przy naciśnięciu klawisza**, podczas eksplorowania klawiszy tylko z Shizuku lub dostępem root. Zobacz [](#typing).
- Polecenia uruchamiające skrót ułatwień dostępu innej usługi wymagają Shizuku lub roota. Zobacz [](#commands).
- Polecenia z grup **Kafelki aplikacji** i **Kafelki systemowe** oraz **Dodaj kafelek systemowy** w ustawieniach panelu szybkich ustawień. Bez Shizuku lub roota kafelek działa tylko wtedy, gdy znajduje się w szybkich ustawieniach systemu, a **Dodaj kafelek systemowy** wyszukuje kafelki w szybkich ustawieniach systemu. Zobacz [](#commands-categories) i [](#display-quick-settings).
- Skróty dodawane przez aplikację podczas działania oraz skróty, które może otworzyć tylko aplikacja ekranu głównego, są widoczne na liście tylko z Shizuku lub dostępem root. Zobacz [](#gestures-app-shortcuts).
- Tych uprawnień wymagają też skrypty i makra naciskające klawisze lub wpisujące tekst poza polem edycji oraz kroki makr zmieniające wymienione wyżej opcje w szybkich ustawieniach. Zobacz [](#scripts) i [](#macros).
- **Aktualizacje i instalacja** > **Zgłaszaj Google Play jako źródło instalacji** wymaga dostępu opisanego w [](#updates-play-installer).

Jeśli przy uruchomieniu Access Tech Screen Reader ma dostęp do Shizuku lub roota, przyznaje sobie uprawnienia wymagane przez włączone funkcje.

#### Przyznaj uprawnienia przez adb {#updates-adb}

Jeśli nie korzystasz z Shizuku, przy ustawieniach wymagających dodatkowego uprawnienia znajdziesz w opisie polecenie adb. Czynność **Skopiuj polecenie** zapisze je w schowku. Podłącz urządzenie do komputera z adb, włącz debugowanie przez USB lub debugowanie bezprzewodowe, uruchom polecenie i wróć do ustawienia.

Polecenie zależy od funkcji.

- Aby użyć opcji **Przywracaj działanie czytania dotykiem**, uruchom poniższe polecenie.

  ```
  adb shell pm grant io.github.aaron_gh.sandfly android.permission.DUMP
  ```

- Aby użyć opcji **Włączaj tryb głośnomówiący po odsunięciu telefonu od ucha**, uruchom poniższe polecenie.

  ```
  adb shell appops set io.github.aaron_gh.sandfly MANAGE_ONGOING_CALLS allow
  ```

- Aby przenieść skróty ułatwień dostępu z Backtalk Aaron, uruchom poniższe polecenie. Zobacz [](#getting-started-backtalk).

  ```
  adb shell pm grant io.github.aaron_gh.sandfly android.permission.WRITE_SECURE_SETTINGS
  ```

Dla opcji **Przywracaj prawidłowe wyjście dźwięku dostępności po rozmowach** adb nie udostępnia uprawnienia. Bez Shizuku przy tym ustawieniu pojawia się polecenie, które jednorazowo resetuje wyjście audio ułatwień dostępu. Przydaje się, gdy po rozmowie mowa nadal jest odtwarzana przez słuchawkę telefonu. Polecenie wskazuje zainstalowany pakiet APK, więc skopiuj je ponownie po aktualizacji Access Tech Screen Reader.

### Użyj dostępu root zamiast Shizuku {#updates-root}

Na urządzeniu z rootem Access Tech Screen Reader może wykonywać polecenia za pomocą dostępu root. Włącz **Shizuku i root** > **Używaj uprawnień root zamiast Shizuku**. Opcja jest domyślnie wyłączona.

Access Tech Screen Reader uruchamia wtedy polecenia przez `su` jako użytkownik `shell`, z którego korzystają też adb i Shizuku. Menedżer dostępu root, np. Magisk lub KernelSU, wyświetli prośbę o przyznanie dostępu Access Tech Screen Reader. Po włączeniu opcji funkcje wymagające Shizuku używają dostępu root. Wyjątkiem jest opcja **Skróty klawiszy głośności przy wygaszonym ekranie**, ukryta w tym trybie. Jeśli `su` nie przyzna dostępu root, w przeglądzie aplikacji i na podzielonym ekranie usłyszysz „Brak dostępu do roota”.

Uwaga: Jeśli `su` na Twoim urządzeniu nie może uruchomić polecenia jako użytkownik `shell`, Access Tech Screen Reader wykonuje je jako użytkownik root. Dodawanie kopii z innych aplikacji do historii schowka i przełącznik hotspotu są wtedy niedostępne.
