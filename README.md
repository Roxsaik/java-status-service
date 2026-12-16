# java-status-service

Кроссплатформенный HTTP-микросервис на **Java 17** и **Apache Maven**, возвращающий статус работы сервиса в формате JSON по маршрутам `/` и `/health`.

Проект настроен с автоматическим CI/CD пайплайном в **GitHub Actions** (`.github/workflows/ci-cd.yml`):
1. **`build-and-test`** = сборка проекта, кэширование зависимостей Maven, запуск юнит-тестов JUnit 5 и сохранение собранного JAR-артефакта (`status-service-jar`).
2. **`docker-build-and-push`** = многоэтапная сборка Docker-образа (`Dockerfile`), автоматическое тегирование (`1.0.<run_number>`, `sha-<commit>`, `latest`) и публикация в GitHub  
