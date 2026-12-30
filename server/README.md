# Сервер ZamerPro

Вход по номеру телефона с одноразовым кодом и переписка внутри объекта.

Запуск из корня проекта: `./gradlew -p server run` (Windows: `.\gradlew.bat -p server run`).
Тесты: `./gradlew -p server test`.

Сервер слушает `127.0.0.1:8080`, эмулятор Android видит его как `http://10.0.2.2:8080`.

| Метод | Путь | Тело / заголовок |
|---|---|---|
| POST | `/auth/code` | `{"phone":"+79123456789"}` |
| POST | `/auth/verify` | `{"phone":"+79123456789","code":"123456"}` |
| POST | `/auth/logout` | `Authorization: Bearer <token>` |
| DELETE | `/me` | `Authorization: Bearer <token>` |

## Объекты и чат

Все запросы требуют `Authorization: Bearer <token>`.

| Метод | Путь | Что делает |
|---|---|---|
| PUT | `/me` | имя пользователя `{"name":"Иван"}` |
| GET, POST | `/sites` | мои объекты, создать `{"name":"Дом"}` |
| DELETE | `/sites/{id}` | удалить объект (создатель) |
| POST | `/sites/{id}/invites` | пригласить `{"phone":"+7..."}` (создатель) |
| GET | `/invites` | мои приглашения |
| POST | `/sites/{id}/invites/answer` | `{"accept":true}` |
| GET | `/sites/{id}/members` | участники |
| DELETE | `/sites/{id}/members/{userId}` | удалить участника или выйти |
| GET | `/sites/{id}/messages?with=&after=&before=` | без `with` — общий чат |
| POST | `/sites/{id}/messages` | `{"clientId","recipientId","text","attachmentIds"}` |
| POST | `/sites/{id}/files` | тело — файл JPEG/PNG до 10 МБ или MP4 до 100 МБ |
| GET | `/sites/{id}/files/{fileId}` | скачать |

Файлы лежат в `MEDIA_DIR` (по умолчанию `server/build/media`).

## Это версия для разработки

- SMS не отправляются: код печатается в консоль сервера.
- Пользователи, объекты и сообщения хранятся в памяти и пропадают при перезапуске.
- Нет HTTPS и ограничения запросов по IP. До подключения настоящих SMS это нужно добавить,
  иначе чужие запросы будут расходовать ваш SMS-баланс.
