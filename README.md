# Приложение для информационной рассылки (Spring Boot + Jakarta Mail)

Курсовая работа: адреса и имена читаются из одного файла, текст письма — из другого,
каждому адресату уходит письмо вида «Добрый день, {name}!» + основной текст.

Приложение консольное (без веб-части): Spring Boot отвечает за конфигурацию, внедрение
зависимостей и почтовый клиент (`spring-boot-starter-mail`, поверх Jakarta Mail —
преемника javax.mail).

## Структура

```
mail-sender/
├── pom.xml
├── data/
│   ├── recipients.txt         адреса и имена: email;Имя
│   ├── message.txt            основной текст письма
│   └── credentials.enc        логин/пароль в зашифрованном виде (создаётся командой encrypt)
└── src/main/
    ├── resources/application.properties   SMTP, тема, приветствие, пути к файлам
    └── java/ru/course/mailer/
        ├── MailerApplication.java         точка входа Spring Boot
        ├── MailerProperties.java          настройки app.* из application.properties
        ├── ConsoleRunner.java             команды encrypt / send (ApplicationRunner)
        ├── ConsoleInput.java              ввод логина, пароля, мастер-пароля
        ├── Recipient.java                 адресат (имя + email)
        ├── RecipientReader.java           чтение и проверка файла адресатов
        ├── MessageTemplateService.java    чтение текста и подстановка {name}
        ├── CredentialsStore.java          шифрование логина и пароля (AES-256-GCM + PBKDF2)
        └── MailService.java               отправка через JavaMailSender
```

## Подготовка почтового ящика

1. Создайте новый тестовый ящик (Yandex или Gmail).
2. Включите двухфакторную аутентификацию и создайте **пароль приложения**
   (обычный пароль для SMTP не подойдёт).
   - Yandex: в настройках разрешите доступ по протоколу IMAP/SMTP и создайте пароль приложения в разделе «Безопасность».
   - Gmail: Аккаунт Google → Безопасность → Пароли приложений.
3. Шлите письма только на свои тестовые адреса: у сервисов есть лимиты на массовую рассылку.

SMTP-настройки лежат в `src/main/resources/application.properties` (`spring.mail.*`).
По умолчанию Yandex: `smtp.yandex.ru`, порт 465, SSL. Для Gmail замените хост на `smtp.gmail.com`.
Для STARTTLS (порт 587) замените строку `spring.mail.properties.mail.smtp.ssl.enable=true` на
`spring.mail.properties.mail.smtp.starttls.enable=true` и порт на 587.

## NixOS

```bash
cd mail-sender
nix-shell
mvn package
```

В IntelliJ IDEA: *File → Open* → выбрать `pom.xml` → *Open as Project*.
JDK: *File → Project Structure → SDK* (подойдёт JDK 17 или новее). Если IDEA не видит maven или JDK,
запустите её из `nix-shell`.

## Использование

1. Сохраните учётные данные (один раз):
   ```bash
   java -jar target/mail-sender-1.0.jar encrypt
   ```
   Введите логин, пароль приложения и придуманный мастер-пароль. В `data/credentials.enc`
   хранится только шифртекст.

2. Проверьте письма без отправки:
   ```bash
   java -jar target/mail-sender-1.0.jar send --dry-run
   ```

3. Отправьте рассылку:
   ```bash
   java -jar target/mail-sender-1.0.jar send
   ```
   Мастер-пароль можно передать переменной окружения `MAIL_MASTER_PASSWORD`.

Запускайте из папки проекта: пути к файлам в `application.properties` относительные.
Любую настройку можно переопределить аргументом, например:
`java -jar target/mail-sender-1.0.jar send --app.subject="Другая тема"`.

### Запуск из IntelliJ IDEA

*Run → Edit Configurations → Spring Boot / Application*: Main class `ru.course.mailer.MailerApplication`,
Program arguments `encrypt` / `send --dry-run` / `send`, Working directory — папка `mail-sender`.
В IDEA нет консоли, поэтому пароль при вводе виден — для `encrypt` удобнее запускать из терминала.

## Как это работает

- **Файл адресатов**: каждая строка `email;Имя`, email проверяется регулярным выражением, плохие строки пропускаются с предупреждением. Строки с `#` — комментарии.
- **Шаблон**: итоговое письмо = `app.greeting` (с подстановкой `{name}`) + пустая строка + текст из `message.txt`; `{name}` можно использовать и внутри текста.
- **Защита пароля**: ключ AES-256 получается из мастер-пароля через PBKDF2-HMAC-SHA256 (210 000 итераций, случайная соль), шифрование AES/GCM; при неверном мастер-пароле расшифровка завершается ошибкой. Логин и пароль подставляются в `JavaMailSender` только в памяти, перед отправкой.
- **Отправка**: письма уходят по одному через `JavaMailSender`, между ними пауза `app.delay-ms`; ошибка одного адреса не прерывает остальные, код возврата процесса — 1 при ошибке.
