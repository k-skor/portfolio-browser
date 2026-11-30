# Specyfikacja Wymagań Funkcjonalnych Modułu Logowania

## 1. Przegląd i Cel Modułu

Moduł logowania odpowiada za uwierzytelnianie użytkowników w aplikacji **Portfolio Browser**, zarządzanie stanem aktywnej sesji oraz identyfikację uprawnień. Aplikacja udostępnia trzy metody dostępu:
1. **Konto Gościa (Anonymous/Guest)** – natychmiastowy dostęp w trybie tylko do odczytu bez konieczności rejestracji.
2. **Logowanie Loginem/E-mailem i Hasłem (Email & Password)** – standardowe uwierzytelnianie z możliwością utworzenia nowego konta.
3. **Logowanie Zewnętrznym Kontem GitHub (OAuth)** – autoryzacja za pośrednictwem serwisu GitHub, umożliwiająca integrację z profilami i projektami deweloperskimi.

---

## 2. Typy Tożsamości i Uprawnień

| Typ Konta | Identyfikator | Zakres Danych | Główne Możliwości | Ograniczenia |
| :--- | :--- | :--- | :--- | :--- |
| **Gość (Guest)** | Tymczasowy UID | Brak danych osobowych | Przeglądanie publicznych projektów i profili | Brak możliwości edycji profilu, polubień, importu z GitHub |
| **Użytkownik E-mail / Hasło** | UID konta | Adres e-mail, nazwa użytkownika, avatar | Personalizacja profilu, dodawanie projektów, ulubione | Brak automatycznej synchronizacji repozytoriów z GitHub do czasu powiązania konta |
| **Użytkownik GitHub** | UID konta + GitHub ID | Adres e-mail, nazwa na GitHub, token OAuth, avatar | Wszystkie funkcje + bezpośredni import projektów i repozytoriów z GitHub | Wymaga autoryzacji w zewnętrznym serwisie GitHub |

---

## 3. Szczegółowe Wymagania Funkcjonalne

### 3.1. Logowanie jako Gość

| ID | Wymaganie | Warunki początkowe | Opis zachowania | Rezultat / Kryteria akceptacji |
| :--- | :--- | :--- | :--- | :--- |
| **FR-GUEST-01** | Wejście do aplikacji bez rejestracji | Użytkownik znajduje się na ekranie powitalnym / logowania | Użytkownik wybiera opcję „Kontynuuj jako gość”. System tworzy anonimową sesję bez pytania o hasło ani dane osobowe. | Utworzenie sesji gościa i przejście do ekranu głównego aplikacji (`Home`). |
| **FR-GUEST-02** | Zachowanie stanu sesji gościa | Aktywna sesja gościa | Sesja jest utrzymywana do momentu wylogowania, wyczyszczenia danych lub zalogowania się na pełne konto. | Użytkownik może korzystać z aplikacji bez ponownych monitów o logowanie przy kolejnych uruchomieniach. |
| **FR-GUEST-03** | Konwersja konta gościa | Użytkownik korzysta z trybu gościa | Użytkownik próbuje wykonać akcję zastrzeżoną dla zarejestrowanych (np. zapisanie projektu, edycja profilu). | Wyświetlenie zachęty / monitu o przejście do pełnego logowania / rejestracji. |

---

### 3.2. Logowanie Loginem i Hasłem

| ID | Wymaganie | Warunki początkowe | Opis zachowania | Rezultat / Kryteria akceptacji |
| :--- | :--- | :--- | :--- | :--- |
| **FR-PWD-01** | Uwierzytelnienie istniejącym hasłem | Użytkownik posiada zarejestrowane konto | Użytkownik wprowadza e-mail i hasło, po czym zatwierdza formularz. System weryfikuje poprawność poświadczeń. | Użytkownik zostaje zalogowany i przekierowany do ekranu głównego aplikacji. |
| **FR-PWD-02** | Rejestracja nowego użytkownika | Użytkownik nie posiada konta | Użytkownik zaznacza opcję tworzenia nowego konta (bądź przechodzi do trybu rejestracji) i podaje poprawny adres e-mail oraz hasło spełniające wymagania bezpieczeństwa. | Utworzenie nowego konta w systemie, zalogowanie użytkownika i przejście do ekranu powitalnego/głównego. |
| **FR-PWD-03** | Walidacja poprawności formatu danych | Formularz logowania / rejestracji | System sprawdza format adresu e-mail oraz niepuste pole hasła przed wysłaniem żądania autoryzacji. | Wyświetlenie walidacyjnych komunikatów błędów przy polach formularza w przypadku nieprawidłowego formatu. |
| **FR-PWD-04** | Wymagania dotyczące siły hasła | Rejestracja nowego konta | System weryfikuje minimalną siłę hasła (np. minimalna długość). | W przypadku zbyt słabego hasła rejestracja jest odrzucana z komunikatem informującym o niespełnionych kryteriach. |
| **FR-PWD-05** | Obsługa błędnych poświadczeń | Błędne hasło lub nieistniejący e-mail | Użytkownik podaje nieprawidłowe dane logowania. | System informuje o niepoprawnym loginie lub haśle, nie ujawniając szczegółów podatnych na enumerację kont. |

---

### 3.3. Logowanie Kontem GitHub

| ID | Wymaganie | Warunki początkowe | Opis zachowania | Rezultat / Kryteria akceptacji |
| :--- | :--- | :--- | :--- | :--- |
| **FR-GH-01** | Logowanie przez OAuth GitHub | Ekran logowania aplikacji | Użytkownik wybiera „Zaloguj przez GitHub”. Aplikacja inicjuje przepływ OAuth (za pośrednictwem platformowego modułu logowania/przeglądarki). | Użytkownik zatwierdza dostęp w GitHubie, po czym powraca do aplikacji jako zalogowany użytkownik. |
| **FR-GH-02** | Pobranie i synchronizacja danych profilu | Pomyślna autoryzacja GitHub | Po otrzymaniu tokena OAuth, aplikacja automatycznie pobiera publiczne dane użytkownika (login, avatar, nazwę) z API GitHuba. | Profil aplikacji zostaje wstępnie wypełniony danymi z GitHuba, a nazwa użytkownika staje się widoczna w nagłówku/profilu. |
| **FR-GH-03** | Zapis tokena dostępowego | Sukces logowania GitHub | Aplikacja bezpiecznie zachowuje uzyskany token dostępu OAuth w lokalnej konfiguracji sesji. | Token jest dostępny dla kolejnych zapytań o repozytoria i projekty użytkownika bez wymogu ponownej autoryzacji. |
| **FR-GH-04** | Anulowanie lub odrzucenie autoryzacji | Użytkownik w oknie autoryzacji GitHub | Użytkownik rezygnuje z logowania, cofa okno autoryzacji lub odrzuca uprawnienia w GitHubie. | Aplikacja powraca do ekranu wyboru logowania, prezentując stosowną informację bez pozostawiania niepełnego stanu. |
| **FR-GH-05** | Błędy komunikacji z API GitHub | Sukces OAuth, błąd pobrania profilu | Token OAuth został przyznany, ale pobranie danych użytkownika z API GitHub zakończyło się błędem (np. brak sieci, limit zapytań). | Aplikacja informuje użytkownika o problemie z pobraniem danych profilowych z możliwością ponowienia. |

---

### 3.4. Konflikty Kont i Łączenie Tożsamości

| ID | Wymaganie | Warunki początkowe | Opis zachowania | Rezultat / Kryteria akceptacji |
| :--- | :--- | :--- | :--- | :--- |
| **FR-LINK-01** | Wykrycie istniejącego konta z tym samym adresem e-mail | Użytkownik loguje się przez GitHub pod adresem e-mail, który jest już przypisany do logowania hasłem (lub odwrotnie) | System wykrywa konflikt tożsamości dla adresu e-mail. | Użytkownik zostaje przekierowany do widoku łączenia kont (`AccountsMerge`) lub otrzymuje komunikat z prośbą o zalogowanie pierwotną metodą. |
| **FR-LINK-02** | Łączenie dostawcy tożsamości z aktywnym kontem | Użytkownik jest zalogowany (np. e-mail/hasło lub gość) | Użytkownik decyduje się powiązać swoje konto z kontem GitHub z poziomu ustawień profilu. | Tożsamość GitHub zostaje dołączona do istniejącego konta użytkownika bez utraty dotychczasowych danych. |

---

### 3.5. Zarządzanie Cyklem Życia Sesji

| ID | Wymaganie | Warunki początkowe | Opis zachowania | Rezultat / Kryteria akceptacji |
| :--- | :--- | :--- | :--- | :--- |
| **FR-SESS-01** | Autologowanie przy starcie aplikacji | Istniejąca ważna sesja w magazynie danych | Aplikacja startuje. Weryfikowany jest status zalogowania użytkownika (gość lub uwierzytelniony). | Użytkownik trafia bezpośrednio do ekranu głównego (`Home`) z przywróconym stanem sesji, z pominięciem ekranu logowania. |
| **FR-SESS-02** | Wylogowanie użytkownika | Aktywna sesja (dowolnego typu) | Użytkownik wybiera akcję „Wyloguj”. | Czyszczenie tokenów, reset konfiguracji lokalnej i natychmiastowe przekierowanie do ekranu powitalnego (`Welcome`). |
| **FR-SESS-03** | Usunięcie konta | Aktywna sesja zalogowanego użytkownika | Użytkownik zleca bezpowrotne usunięcie swojego konta i danych. | Wywołanie usunięcia konta w usłudze uwierzytelniania, wyczyszczenie konfiguracji i przekierowanie do ekranu powitalnego. |
| **FR-SESS-04** | Wygasła lub unieważniona sesja | Zmiana tokena, unieważnienie sesji na serwerze | Żądanie API zwraca błąd braku autoryzacji sesji. | Bezpieczne zakończenie sesji lokalnej, wyczyszczenie pamięci podręcznej i powrót do ekranu logowania z odpowiednim komunikatem. |
