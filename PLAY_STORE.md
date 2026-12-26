# Чеклист публикации ZamerPro в Google Play

Техническая подготовка в репозитории уже сделана: `applicationId` = `com.zamerpro.app`, minify для release, FileProvider для PDF.

## 1. Аккаунт и подпись

1. Зарегистрируйте [Google Play Console](https://play.google.com/console) (разовый взнос $25).
2. Создайте release-keystore **локально** (файл не коммитить):

```bash
mkdir keystore
keytool -genkeypair -v -keystore keystore/zamerpro-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias zamerpro
```

3. Скопируйте `keystore.properties.example` → `keystore.properties` и заполните пароли.
4. Соберите AAB:

```bash
./gradlew :app:bundleRelease
```

Готовый файл: `app/build/outputs/bundle/release/app-release.aab`.

Без `keystore.properties` release подписывается debug-ключом — **в Play такой AAB загружать нельзя**.

## 2. Карточка приложения

- Название: ZamerPro
- Краткое описание (до 80 символов): расчёт материалов и стоимости работ по объекту.
- Полное описание: замеры комнат, материалы, смета, PDF-отчёт и отправка в VK/Telegram через системный шеринг.
- Иконка 512×512, feature graphic 1024×500.
- Скриншоты телефона: список объектов, комнаты, материалы, стоимость, PDF.

## 3. Политика и Data safety

- Privacy Policy URL обязателен. Даже для офлайн-приложения нужна страница: данные хранятся только на устройстве, аккаунта и трекинга нет.
- Data safety: нет сбора данных, нет передачи третьим лицам (если не добавляли аналитику).
- Контент-рейтинг: заполнить опросник.

## 4. Тестирование → production

1. Внутреннее тестирование: загрузить AAB, добавить тестеров.
2. Проверить PDF и «Поделиться» (chooser: Telegram, VK, почта, Диск).
3. Closed/Open testing по желанию.
4. Production: страны, цена (бесплатно), отправить на проверку.

## 5. Версии

- `versionCode` увеличивать на 1 с каждой загрузкой.
- `versionName` — человекочитаемая (сейчас `1.0.0`).
