# Qaita 2.0 — Киімдерді сатып алу және сату платформасы

№14 емтихан жобасы. Қазақ тіліндегі Java Swing қосымшасы. Java 17+, Maven, SQLite JDBC, FlatLaf.

## IntelliJ IDEA
1. Архивті БӨЛЕК жаңа бумаға ашыңыз.
2. IntelliJ IDEA → File → Open → ішіндегі Qaita бумасы немесе pom.xml.
3. Maven Load / Reload All Maven Projects. JDK 17 немесе 21 ұсынылады.
4. src/main/java/kz/qaita/Main.java файлын ашып, main жанындағы жасыл ▶ басыңыз.
5. Кіру: **aida / Qaita2026!**. «Демо деректерін толтыру» батырмасы немесе «Тіркелу» арқылы жаңа аккаунт.

Терминал: mvn clean test; mvn clean package; java -jar target/qaita-market-2.0.0.jar

## Функционал
- Кіру / тіркелу, жеке профиль, PBKDF2 тұздалған пароль хэші.
- 34 демо хабарландыру, 12 қала, 17 аяқ киім хабарландыруы, 22 фотосурет. Іздеу, баға/санат/қала, сұрыптау.
- Qaita Stylist: бюджет, киім, аяқ киім өлшемі, стиль, қала → толық образ. Күнделікті стильге 30 000 ₸, M, 38 параметрінде 24 000 ₸-ге 4 тауар табылады (таза демо базада).
- Менің себетім: БД-да әр аккаунтқа жеке, бірегей тауарлар, жалпы баға, жою.
- Төлем: алдын ала анықталған Qaita Demo 4242 / 5555 карта, алғашқы 250 000 ₸ виртуалды баланс. Нақты карта нөмірі, CVV, банк қосылымы, нақты ақша жоқ.
- Менің сатып алуларым: сәтті мәмілелер тарихы.
- Сату, Менің хабарландыруларым: CRUD, фото, статус; Профиль: өз мәліметін өңдеу, өшіру және шығу.

## Демонстрация қадамдары
1. aida / Qaita2026! арқылы кіру, каталогта қала мен «Аяқ киім» сүзгісін көрсету.
2. Qaita Stylist → 30000 / M / 38 / Күнделікті / Барлық қала → Образ таңдау.
3. Образды себетке қосу → Демо карта тіркеу → Төлеу → растау → Менің сатып алуларым.
4. Сату → хабарландыру қосу, өңдеу, өшіру. Шығып қайта кіріп, деректер сақталғанын көрсету.

## Құрылым
- domain: Item, User, Outfit, DemoCard, OrderReceipt және т.б.
- application/port: Repository интерфейстері.
- application/service: MarketService, AccountService, CommerceService, OutfitService, PasswordHasher, CatalogSort, SortStrategy.
- infrastructure: Database, Jdbc*Repository.
- ui: AuthPanel, MarketPanel, ItemForm, Theme, Async.
- resources/db: schema.sql, seed.sql, seed_v2.sql; resources/images: 22 демо өнім фотосуреті.
- tests: MarketServiceTest, SwingWorkerTest, CommerceV2Test, UiPreview.
- docs: REPORT_KZ.md, DEFENSE_KZ.md, QA_KZ.md, test-results-v2.txt, screenshots.

## Дерекқор
База: үй бумасындағы .qaita/market.sqlite. Бірінші іске қосуда автоматты seed, бұрынғы база user_version=2 арқылы деректерді өшірмей миграцияланады. Демо профильдер: aida, aruzhan, dana (Qaita2026!). Бұрынғы нұсқада қолмен қосылған, тіркелгі дерегі болмаған профильдерге пароль автоматты берілмейді; жаңа тіркелгі жасауға болады.

users, credentials, categories, listings, cart_items, demo_cards, purchases, checkout_orders, checkout_lines. FK, UNIQUE, CHECK. Checkout бір транзакцияда баланс, статус, тапсырыс, мәміле, себет өзгерістерін орындайды. Қате болса rollback.

## Тексеру
17 JUnit тесті 17/17 сәтті. Maven Central-ға Java желілік қосылуы шектелгендіктен, нақты тәуелділіктермен ECJ Java 17 компиляциясы және JUnit Console қолданылды. Maven жинағын, нақты Windows терезесі мен диалогтарын өз компьютеріңізде тексеріңіз. 9 Swing көрінісі offscreen рендерленген. Оқу жобасы локалды; Stylist — түсіндірілетін ережелік алгоритм, AI қызметі емес. Виртуалды төлем нақты банкке қосылмайды.

GitHub және Academo жүктеуді студент орындайды. Титулға студент/топ/оқытушы мен нақты репозиторий URL-ін енгізіңіз.
