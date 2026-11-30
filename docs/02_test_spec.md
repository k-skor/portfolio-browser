# Specyfikacja wymagań testów aplikacji

## 1. Przegląd testów aplikacji

Testy pokrywają wszystkie moduły warstwy logiki biznesowej oraz wybrane najważniejsze moduły warstwy dostępu do danych aplikacji **Portfolio Browser**. Testy pomijają warstwę widoku aplikacji.
Projekt posiada wyłącznie testy jednostkowe modułów zdefiniowanych w bieżącym pliku. Nie posiada automatycznych testów UI, testów integracyjnych.
Testy pokrywają kod obu platform docelowych: **Android** i **iOS** znajdujący się w module `shared`.

---

## 2. Testy aplikacji

## Spis kluczowych wymagań

| ID | Wymaganie |
| :--- | :--- |
| **TEST-LOGIN-01** | Osługa logowania anonimowego (Guest) |
| **TEST-LOGIN-02** | Osługa logowania emailem i hasłem |
| **TEST-LOGIN-03** | Osługa logowania OAuth: GitHub |

---

##  Status implementacji

| Nazwa | Moduł `shared` | Status implementacji | Pokrycie kodu |
| :--- | :--- | :--- | :--- |
| **Login** | `business` | ✅ | - |
| **Onboarding** | `business` | ✅ | - |
| **Pofile** | `business` | ❌ | - |
| **Project List** | `business` | ❌ | - |
| **Project Details** | `business` | ❌ | - |
| **GitHub Repository** | `repository` | ❌ | - |
| **Firestore Repository** | `repository` | ❌ | - |
| **Orbit Store** | `store` | ❌ | - |
| **GitHub API** | `api` | ❌ | - |
| **Azure Search API** | `api` | ❌ | - |