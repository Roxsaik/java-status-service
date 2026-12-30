# Java Status Service 1.1.0

Сервис на Java 17 и Maven возвращает имя приложения, статус, версию и время UTC.
Внешние БД, очереди и API не требуются. Порт по умолчанию — 8080.

## Локальный запуск

С установленными Maven и JDK 17 выполните в корне проекта

```sh
mvn -B clean verify
java -jar target/status-service-1.1.0.jar
```

В другом терминале проверьте API (для Windows вместо python3 можно использовать py).

```sh
curl -fsS http://127.0.0.1:8080/
curl -i 'http://127.0.0.1:8080/health?expected=1.0.0'
curl -i 'http://127.0.0.1:8080/health?expected=1.1.0'
python3 tests/e2e.py http://127.0.0.1:8080
```

Оператор видит HTTP 409 и актуальную версию при расхождении. С правильной версией ожидаются HTTP 200 и UP.
Переменные BIND_ADDRESS и PORT управляют адресом и портом процесса.

## Docker и GHCR

Сборка и запуск из локального каталога

```sh
docker build -t status-local .
docker run --rm -p 127.0.0.1:8080:8080 status-local
```

Для опубликованной сборки скопируйте IMAGE из Summary шага image или выполните на Linux в нужном коммите

```sh
IMAGE=ghcr.io/roxsaik/java-status-service:1.1.0-$(git rev-parse HEAD | cut -c1-12)
docker pull "$IMAGE"
docker run --rm -p 127.0.0.1:8080:8080 "$IMAGE"
```

## GitHub Actions

При pull request в main параллельно выполняются Semgrep (Java), Trivy (прямые и транзитивные зависимости из CycloneDX SBOM), Gitleaks (история Git) и восемь тестов JUnit. При находках Semgrep или Gitleaks, уязвимостях HIGH/CRITICAL или сбое тестов образ не публикуется. Скрипт ci/verify_sca.py сравнивает состав SBOM со списком проверенных пакетов Trivy и блокирует пустой или неполный результат. В артефакте sca сохраняются оба JSON-файла. Журналы проверок доступны в Actions. Отчёты и JAR сохраняются в артефактах junit, e2e и status-service-jar.

После проверок Docker собирает JAR в Maven/JDK и копирует его в образ JRE. Два E2E-сценария проверяют контракт API и распознавание несовпадающей версии. При push в main или ручном запуске на main тот же образ получает тег 1.1.0-<12 знаков SHA>. В GHCR его отправляет job image с временным GITHUB_TOKEN. Job deploy получает неизменяемый digest.

## Учебная ВМ

По умолчанию ci/guest.sh создаёт временную Ubuntu 24.04 в QEMU с собственной ОС и Docker Engine. SSH доступен через перенаправление локального порта 2222 на порт 22 гостя. Одноразовые ключи генерируются для запуска, ключ сервера проверяется. Публичный образ скачивает Docker внутри гостя. Контейнер приложения во время деплоя запускается только в гостевой ОС. После контрольных запросов ВМ останавливается. Для повторения на своём Linux x86_64 нужны sudo, KVM (предпочтительно), Ansible с community.docker и доступ к публичному GHCR.

## Постоянный сервер

Вручную выберите Run workflow → main → production. В Environment production задайте DEPLOY_HOST, DEPLOY_USER, DEPLOY_SSH_KEY и DEPLOY_KNOWN_HOSTS (проверенная запись сервера). Требуется Linux amd64 с Docker, Python 3, requests и доступом пользователя к Docker, SSH на порту 22. Порт 8080 на loopback должен быть свободен или принадлежать этому сервису. Не коммитьте ключи и пароли.

В обоих режимах ci/deploy.sh выполняет Ansible два раза через SSH. Playbook проверяет /health?expected=1.1.0 на целевой машине. Второй запуск должен показать changed=0, unreachable=0, failed=0. Ошибка завершает workflow. Тег, digest и обе проверки доступны в Summary.
