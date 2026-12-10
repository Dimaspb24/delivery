# Демо проект к курсу "Domain Driven Design и Clean Architecture на языке Java"
📚 Подробнее о курсе: [microarch.ru/courses/ddd/languages/java](https://microarch.ru/courses/ddd/languages/java?utm_source=gitlab&utm_medium=repository)

---

## Условия использования

Вы можете использовать и модифицировать данный код **в образовательных целях**, при условии сохранения ссылки на курс и оригинального источника.

---

# Запросы к БД
```
SELECT * public.assignments;
SELECT * FROM public.couriers;
SELECT * FROM public.orders;
SELECT * public.outbox;
```

# Очистка БД (все кроме справочников)
```
DELETE FROM public.assignments;
DELETE FROM public.couriers;
DELETE FROM public.orders;

DELETE FROM public.outbox;
```

# Генерация HTTP сервера

Maven-плагин OpenAPI Generator генерирует интерфейсы и DTO из
[`src/main/openapi/delivery.yaml`](src/main/openapi/delivery.yaml) в фазе `generate-sources`.
Контракт основан на [system-design, коммит `50620b5`](https://gitlab.com/microarch-ru/ddd-in-practice/system-design/-/blob/50620b5e2db5b8cb1fe79483b179f3aa269b672a/services/delivery/contracts/openapi.yml).
Поле `Error.code` содержит числовой код HTTP-статуса (`integer/int32`).
Некорректный запрос возвращает HTTP `400`. Если запрос валиден, но сценарий завершается доменной ошибкой,
сервер возвращает HTTP `409` и описание причины в `Error.message`.
В IntelliJ IDEA запустите `compile` в окне Maven. Для проверки API импортируйте этот же YAML в Postman
и используйте базовый адрес `http://localhost:8082`.

```
mvn clean compile
```

# Диспетчеризация Quartz

Интервал задачи задаёт `app.jobs.assign-orders.interval`. Переменная окружения
`ASSIGN_ORDERS_INTERVAL` позволяет изменить его, например на `2s`. По умолчанию используется `1s`.

# Генерация gRPC клиента из Protobuf

Maven генерирует клиент Geo из [`src/main/proto/geo.proto`](src/main/proto/geo.proto) на этапе сборки.
Для локальной проверки запустите `docker compose up -d postgres geo` в Infrastructure, затем запустите Delivery.
Создайте заказ с улицей `Серверная` и проверьте его точку `(6, 6)` в списке незавершённых заказов.

Адрес Geo задают `GEO_SERVICE_GRPC_HOST` и `GEO_SERVICE_GRPC_PORT` (по умолчанию `localhost:5004`).
`GEO_SERVICE_GRPC_TIMEOUT` задаёт тайм-аут вызова, по умолчанию `2s`.
Если вызов Geo завершается сбоем или ответ не содержит точки доставки, создание заказа возвращает HTTP `500`.
Если координаты полученной точки выходят за границы карты, создание заказа возвращает HTTP `409` с указанием нарушенной границы.

```
mvn clean compile
```
# Генерация интеграционных событий Kafka из Protobuf
```
mvn clean compile
```

## Лицензия

Код распространяется под лицензией [MIT](./LICENSE).  
© 2025 microarch.ru
