# ОТЧЕТ ПО HW4

ФИО, группа, email

## Цель работы

Реализация многопользовательского клиент-серверного приложения синхронизации файловой директории по протоколу TCP с использованием Java + Netty, включая параллельную передачу файлов и режим DMA.

## Декларация

Заполните в соответствии с требованиями задания и политики курса.

## Язык и framework

Java 17 + Netty 4.1.x

## Архитектура решения

- `ServerMain`: TCP сервер, прием control/data соединений.
- `ConnectionModeHandler`: определение типа соединения (`CONTROL` / `DATA`) по `HELLO`.
- `ControlSyncHandler`: обработка `FILE_LIST`, расчет `SYNC_PLAN`.
- `DataUploadHandler`: прием `UPLOAD` + поток байт файла, запись на диск, проверка SHA-256.
- `ClientMain`: сканирование директории, `FILE_LIST`, получение `SYNC_PLAN`, параллельные загрузки.
- `DataUploadClientHandler`: отправка файла в режимах DMA (`DefaultFileRegion`) и non-DMA (`ChunkedFile`).

## Ключевые фрагменты бизнес-протокола

Вставьте скриншоты/фрагменты кода из:

- `src/main/java/edu/hse/mydrive/common/JsonCodec.java`
- `src/main/java/edu/hse/mydrive/server/ControlSyncHandler.java`
- `src/main/java/edu/hse/mydrive/server/DataUploadHandler.java`
- `src/main/java/edu/hse/mydrive/client/DataUploadClientHandler.java`

## Подтверждение работы

- Приложить WireShark скриншоты.
- Перечислить переданные файлы (имя, размер).
- Показать пример параллельной передачи нескольких файлов.

## Наблюдения по TCP

- MSS и Window в процессе обмена.
- Признаки slow start.
- Признаки congestion и смягчение.
- Дополнительные наблюдения.

## Замеры DMA / non-DMA

Сделайте таблицу/график по размерам:

- 50 MB
- 100 MB
- 250 MB

и сравните время передачи в режимах `useDma=true/false`.

## Выводы

Кратко сформулируйте, как архитектурные решения повлияли на производительность и надежность синхронизации.
