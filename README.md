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
Контракт скопирован из [system-design, коммит `50620b5`](https://gitlab.com/microarch-ru/ddd-in-practice/system-design/-/blob/50620b5e2db5b8cb1fe79483b179f3aa269b672a/services/delivery/contracts/openapi.yml).
В IntelliJ IDEA запустите `compile` в окне Maven. Для проверки API импортируйте этот же YAML в Postman
и используйте базовый адрес `http://localhost:8082`.

```
mvn clean compile
```

# Генерация gRPC клиента из Protobuf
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