# GitHub Repositories Proxy API

Prosta aplikacja Spring Boot, która udostępnia endpoint do pobierania repozytoriów GitHub danego użytkownika.
Aplikacja działa jako proxy do GitHub REST API v3 i zwraca tylko dane wymagane w zadaniu.

---

## Zakres aplikacji

Aplikacja:

- pobiera listę repozytoriów użytkownika GitHub
- odrzuca repozytoria będące forkami
- dla każdego repozytorium pobiera listę branchy
- dla każdego brancha zwraca nazwę oraz SHA ostatniego commita
- obsługuje przypadek nieistniejącego użytkownika (404)

Aplikacja nie obsługuje:
- paginacji
- security
- cache
- retry, resilience, circuit breakerów
- WebFlux
- podziału na DTO, domeny, moduły

---

## Stack technologiczny

- Java 25
- Spring Boot 4.0.1
- Gradle (Kotlin DSL)
- Spring WebMVC
- Spring RestClient
- WireMock (testy integracyjne)

---

## Wymagania

- Java 25
- Gradle Wrapper (dołączony do projektu)

---

## Uruchomienie aplikacji

```bash
./gradlew bootRun
```

Aplikacja startuje domyślnie pod adresem:
http://localhost:8080

---

## Testy

W projekcie znajdują się wyłącznie testy integracyjne.
GitHub API jest emulowane przy pomocy WireMock.

```bash
./gradlew test
```

---

## Endpoint API

### GET /users/{username}/repositories

Zwraca listę repozytoriów użytkownika GitHub, które nie są forkami.
Dla każdego repozytorium zwracana jest lista branchy wraz z SHA ostatniego commita.

Przykład:
```bash
curl http://localhost:8080/users/octocat/repositories
```

Przykładowa odpowiedź:
```json
[
  {
    "repositoryName": "example-repo",
    "ownerLogin": "octocat",
    "branches": [
      {
        "name": "main",
        "lastCommitSha": "a1b2c3d4"
      }
    ]
  }
]
```

---

## Obsługa błędów

### Nieistniejący użytkownik GitHub

Jeżeli użytkownik nie istnieje, aplikacja zwraca 404 w formacie:

```json
{
  "status": 404,
  "message": "Not Found"
}
```

---

## Architektura

- Controller – wystawia endpoint HTTP
- Service – logika biznesowa
- Client – komunikacja z GitHub API

Wszystkie klasy znajdują się w jednym pakiecie.
Projekt nie używa DDD ani architektury heksagonalnej.

---

## Źródło danych

GitHub REST API v3:
https://developer.github.com/v3
