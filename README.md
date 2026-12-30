# java-status-service · Key Project

Java 17, Maven, HTTP 8080. GET / и /health возвращают service, status, version и timestamp UTC. Базы данных, очереди и внешних API у приложения нет.

## Локальная проверка

Запустите `mvn -B clean verify`, затем `docker build -t status-local .` и `docker run --rm -p 8080:8080 status-local`. Из другого терминала Linux выполните `BASE_URL=http://localhost:8080 python3 tests/status_api.py`.

## GitHub Actions

PR в main запускает Semgrep для Java, Trivy для разрешённых Maven runtime-зависимостей, Gitleaks для истории Git и JUnit. HIGH/CRITICAL в SCA, находки SAST или секреты блокируют сборку. Dockerfile собирает JAR в Maven/JDK и копирует его в образ JRE. E2E запрашивает оба маршрута, проверяет HTTP 200, тип содержимого, идентификатор, статус, версию и свежесть времени. JUnit и E2E доступны в Artifacts, результаты сканеров — в журналах jobs.

После push в main или ручного запуска на main тот же протестированный образ получает тег ghcr.io/roxsaik/java-status-service:1.0.0-<первые 12 символов SHA>. После публикации deploy получает ссылку с digest. Ошибка проверки останавливает зависимые этапы.

## Удалённый сервер

Нужны отдельный Linux amd64 с Docker Engine, Python 3 и библиотекой requests, доступный по SSH на порту 22 с GitHub-hosted runner. Пользователю деплоя нужен доступ к Docker. Порт 8080 должен быть свободен либо занят контейнером этого проекта. Используйте публичный GHCR package или заранее настройте на сервере защищённый доступ на чтение приватного образа.

В GitHub Environment production задайте Secrets DEPLOY_HOST, DEPLOY_USER, DEPLOY_SSH_KEY и DEPLOY_KNOWN_HOSTS (строка known_hosts для адреса сервера с независимо проверенным ключом хоста). Для публикации используется GITHUB_TOKEN с packages:write.

Playbook приводит именованный контейнер к опубликованному digest и проверяет /health на самом сервере. Workflow повторяет реальный деплой, проверяет changed=0, unreachable=0 и failed=0. В Summary успешного запуска находятся тег, digest и результат повторного прогона. Для ручной проверки выполните на сервере curl -fsS http://127.0.0.1:8080/health.
