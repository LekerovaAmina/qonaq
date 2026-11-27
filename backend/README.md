# Qonaq — бэкенд

Путешествия по Казахстану: ужины у местных семей, туры гидов, карта природных мест и памятников, правила поведения для иностранцев, загруженность нацпарков.

Стек: Java 21+ (работает и на 23–25), Spring Boot 3.3, PostgreSQL 16, Flyway, JWT. Без Lombok — геттеры и сеттеры написаны явно.

## Запуск

### Вариант 1. Docker (проще всего)

Из корня репозитория (папка `qonaq/`):

```bash
docker compose up --build
```

### Вариант 2. Локально

1. Создать в pgAdmin пустую базу `qonaq` (пользователь `postgres`). Если пароль `postgres` не `postgres`, укажите свой в `application.yml` (`password`) или переменной `DB_PASSWORD`.
2. Запустить:

```bash
./mvnw spring-boot:run      # или: mvn spring-boot:run
```

Таблицы и демо-данные создаёт Flyway при первом запуске. Слоты на 7 дней вперёд создаются автоматически.

- API: http://localhost:8080/api/v1
- Swagger (все эндпоинты, можно пробовать запросы): http://localhost:8080/swagger-ui.html

### Телефон в той же Wi-Fi сети

В приложении указывайте не `localhost`, а IP компьютера, например `http://192.168.1.5:8080/api/v1`.

## Демо-аккаунты (пароль у всех `demo1234`)

| Email | Роль | Для чего |
| --- | --- | --- |
| li.wei@demo.kz | Турист, язык zh | Главный сценарий демо |
| anna@demo.kz | Турист, язык en | Второй турист |
| aigul@demo.kz | Хозяйка, Алматы | Бешбармак, баурсаки |
| zhanar@demo.kz | Хозяйка, Астана | Ужин и домбра |
| saule@demo.kz | Хозяйка, аул Саты | Ужин после Кольсая |
| erlan@demo.kz | Гид | Туры на Кольсай, Чарын, БАО |
| newhost@demo.kz | Хозяйка, не проверена | Показать верификацию |
| admin@demo.kz | Админ | Верификация, выплаты, жалобы |

## Эндпоинты

Все запросы — с префиксом `/api/v1`. Защищённые — с заголовком `Authorization: Bearer <token>`. Параметр `lang` = `en | zh | ru | kk`.

### Открытые

| Метод | Путь | Что делает |
| --- | --- | --- |
| POST | `/auth/register`, `/auth/login` | Регистрация и вход → `token` |
| GET | `/places?type=NATURE\|CITY_SIGHT\|MONUMENT&cityId=&lang=` | Точки для карты Казахстана |
| GET | `/places/{id}` | Одно место |
| GET | `/cities` | Города |
| GET | `/cities/{id}/places?type=` | Популярные места и памятники города |
| GET | `/rules?category=LAW\|CUSTOM\|TABLE\|PRACTICAL&lang=` | Правила для туристов, штрафы в МРП и ₸ |
| GET | `/phrasebook` | Разговорник (kk + транслит + ru/en/zh) |
| GET | `/parks` | Нацпарки с индексом загруженности |
| GET | `/parks/{id}/load` | Индекс сейчас + прогноз на 7 дней |
| GET | `/experiences?type=&city=&parkId=&lang=` | Лента ужинов и туров (координаты округлены) |
| GET | `/experiences/{id}` | Карточка + слоты + маршрут тура |
| GET | `/experiences/{id}/reviews` | Отзывы |

### Турист

| Метод | Путь | Что делает |
| --- | --- | --- |
| POST | `/bookings` | Бронь `{slotId, guests}`, заголовок `Idempotency-Key` |
| GET | `/bookings/my` | Мои брони |
| POST | `/bookings/{id}/cancel` | Отмена: 48+ ч — 100%, позже — 50% |
| POST | `/payments/{bookingId}/pay` | Оплата `{method: CARD\|ALIPAY\|WECHAT}` |
| GET | `/payments/{bookingId}` | Статус оплаты (опрашивать раз в 1–2 с) |
| GET | `/bookings/{id}/offline-pack?lang=` | Всё для офлайна: адрес, телефон, маршрут, границы карты, разговорник, правила |
| GET / POST | `/chats/{bookingId}/messages?since=` | Чат с автопереводом |
| POST | `/reviews` | Отзыв `{bookingId, rating, text}` после встречи |
| POST | `/parks/{id}/checkins` | Чек-ин `{clientUuid}` |
| POST | `/parks/{id}/issues` | Жалоба `{clientUuid, type: TRASH\|TOILET\|OTHER, comment, photoUrl, lat, lng}` |

### Хозяин / гид

| Метод | Путь | Что делает |
| --- | --- | --- |
| POST | `/experiences` | Создать ужин / мастер-класс / тур (тур — только гид) |
| POST | `/experiences/{id}/slots` | Добавить слот |
| GET | `/experiences/my` | Мои впечатления |
| GET | `/bookings/my` | Брони на мои впечатления |
| POST | `/bookings/{id}/complete` | Встреча состоялась → начисление |
| GET | `/payouts/my` | Заработано и к выплате |

### Админ

`GET /admin/verifications`, `POST /admin/verifications/{userId}/approve`, `GET /admin/payouts`, `POST /admin/payouts/{id}/paid`, `GET /admin/issues`, `PATCH /admin/issues/{id}`.

## Как устроены важные части

- **Бронь** (`BookingService.create`) — одна транзакция: атомарный `UPDATE slots ... WHERE seats_left >= :guests`, затем бронь и платёж. Проверено: 12 одновременных запросов на 8 мест → 8 броней, 4 отказа `NO_SEATS`.
- **Оплата** — `PENDING → HELD → RELEASED → PAID_OUT`, ветки `FAILED / EXPIRED / REFUNDED`. Запрещённый переход — ошибка, каждый переход пишется в `payment_events`. На демо работает `MockPaymentProvider`: подтверждает оплату через 2 секунды.
- **15 минут на оплату** — `BookingExpiryJob` раз в минуту отменяет неоплаченные брони и возвращает места.
- **Загруженность парков** — `ParkLoadService`, раз в 15 минут. Пробки из 2ГИС учитываются, если задан `TWOGIS_KEY`; без ключа вес пробок распределяется на остальные факторы. Формат запроса к Routing API нужно сверить с docs.2gis.com.
- **Перевод чата** — `DemoTranslationClient` знает типовые фразы. Для продакшена — своя реализация `TranslationClient` через LLM.
- **Деньги** — `bigint` в тиынах (1 ₸ = 100 тиын).

## Перед демо проверить

- Координаты мест в `V2__seed_reference.sql` примерные — сверить в 2ГИС.
- Штрафы посчитаны по МРП 2026 года (4 325 ₸), см. `qonaq.mrp` в `application.yml`.
