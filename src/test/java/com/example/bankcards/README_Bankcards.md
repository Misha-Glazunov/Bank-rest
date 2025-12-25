# Bank Cards Management System

Система управления банковскими картами с Spring Boot, Spring Security и JWT.

## Функциональность

### Для администратора:
- Создание, блокировка, активация, удаление карт
- Управление пользователями (CRUD)
- Просмотр всех карт с фильтрацией

### Для пользователя:
- Просмотр своих карт с поиском и пагинацией
- Запрос на блокировку карты
- Переводы между своими картами
- Просмотр баланса

## Технологии

- Java 17
- Spring Boot 3.2.0
- Spring Security + JWT
- Spring Data JPA
- PostgreSQL
- Liquibase
- Docker + Docker Compose
- OpenAPI 3 (Swagger)
- Jasypt для шифрования

## Запуск приложения

### 1. Предварительные требования
- Java 17+
- Maven 3.9+
- Docker & Docker Compose
- PostgreSQL (если запуск без Docker)

### 2. Запуск с Docker Compose
```bash
# Клонировать репозиторий
git clone <repository-url>
cd bank_rest

# Запустить приложение и базу данных
docker-compose up -d

# Приложение будет доступно по адресу:
# http://localhost:8080
# Swagger UI: http://localhost:8080/swagger-ui.html