# Specyfikacja wymagań testów aplikacji

## 1. Przegląd testów aplikacji

Testy pokrywają wszystkie moduły warstwy logiki biznesowej oraz wybrane moduły warstwy dostępu do danych aplikacji **Portfolio Browser**. Testy pomijają warstwę widoku aplikacji.
Projekt posiada wyłącznie testy jednostkowe modułów zdefiniowanych w bieżącym pliku. Nie posiada automatycznych testów UI, testów integracyjnych.
Testy pokrywają kod obu platform docelowych: **Android** i **iOS** znajdujący się w module `shared`.

---

## 2. Testowane moduły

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