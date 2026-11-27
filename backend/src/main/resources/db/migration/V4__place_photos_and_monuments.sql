-- Фото мест: приложение ищет картинку в Википедии по photo_query (лицензии CC, кэшируется на телефоне).
alter table places add column photo_query text;

update places set photo_query = 'Каинды озеро' where name_en = 'Kaindy Lake';
update places set photo_query = 'Кольсайские озёра' where name_en = 'Kolsai Lakes';
update places set photo_query = 'Чарынский каньон' where name_en = 'Charyn Canyon';
update places set photo_query = 'Большое Алматинское озеро' where name_en = 'Big Almaty Lake';
update places set photo_query = 'Поющий бархан Алтын-Эмель' where name_en = 'Singing Dune, Altyn-Emel';
update places set photo_query = 'Шымбулак горнолыжный курорт' where name_en = 'Shymbulak';
update places set photo_query = 'Бурабай озеро' where name_en = 'Burabay (Borovoe)';
update places set photo_query = 'Бозжыра' where name_en = 'Bozzhyra';
update places set photo_query = 'Аксу-Джабаглинский заповедник' where name_en = 'Aksu-Zhabagly';
update places set photo_query = 'Балхаш озеро' where name_en = 'Lake Balkhash';
update places set photo_query = 'Мавзолей Ходжи Ахмеда Ясави' where name_en = 'Mausoleum of Khoja Ahmed Yasawi';
update places set photo_query = 'Тамгалы петроглифы' where name_en = 'Tamgaly Petroglyphs';
update places set photo_query = 'Мавзолей Айша-Биби' where name_en = 'Aisha Bibi Mausoleum';
update places set photo_query = 'Байтерек монумент' where name_en = 'Baiterek Tower';
update places set photo_query = 'Медеу каток' where name_en = 'Medeu';
update places set photo_query = 'Кок-Тобе Алматы' where name_en = 'Kok-Tobe';
update places set photo_query = 'Вознесенский кафедральный собор Алматы' where name_en = 'Ascension Cathedral';
update places set photo_query = 'Зелёный базар Алматы' where name_en = 'Green Bazaar';
update places set photo_query = 'Центральный государственный музей Республики Казахстан' where name_en = 'Central State Museum';
update places set photo_query = 'Хан Шатыр' where name_en = 'Khan Shatyr';
update places set photo_query = 'Хазрет Султан мечеть' where name_en = 'Hazrat Sultan Mosque';
update places set photo_query = 'Дворец мира и согласия' where name_en = 'Palace of Peace and Reconciliation';
update places set photo_query = 'Нур Алем' where name_en = 'Nur Alem (EXPO)';
update places set photo_query = 'Караван-Сарай Туркестан' where name_en = 'Karavan Saray';
update places set photo_query = 'Шымкент площадь Ордабасы' where name_en = 'Ordabasy Square';
update places set photo_query = 'Актау набережная Каспийское море' where name_en = 'Aktau Embankment';

-- Новые исторические памятники (координаты примерные — сверить в 2ГИС)
insert into places (type, city_id, region, name_ru, name_en, name_zh, description_ru, description_en, tip_ru, tip_en, distance_from_city_km, unesco, lat, lng, photo_query) values
('MONUMENT', '00000000-0000-0000-0001-000000000004', 'Туркестанская область', 'Городище Отрар', 'Otrar Ancient Settlement', '讹答剌古城',
 'Руины одного из крупнейших городов Великого шёлкового пути, родина философа аль-Фараби.',
 'Ruins of one of the largest cities on the Great Silk Road, birthplace of the philosopher al-Farabi.',
 'Удобно совместить с мавзолеем Арыстан-Баб — они рядом.', 'Combine with the Arystan Bab mausoleum nearby.', 50, false, 42.85, 68.30, 'Отрар городище'),
('MONUMENT', '00000000-0000-0000-0001-000000000004', 'Туркестанская область', 'Мавзолей Арыстан-Баб', 'Arystan Bab Mausoleum', '阿雷斯坦巴布陵墓',
 'Мавзолей наставника Ходжи Ахмеда Ясави. По традиции паломники сначала посещают его, а потом Туркестан.',
 'The mausoleum of Khoja Ahmed Yasawi''s teacher. Pilgrims traditionally visit it before Turkestan.',
 'Святое место: закрытая одежда.', 'A sacred site: dress modestly.', 50, false, 42.84, 68.27, 'Мавзолей Арыстан-Баба'),
('MONUMENT', '00000000-0000-0000-0001-000000000001', 'Алматы', 'Монумент Независимости', 'Independence Monument', '独立纪念碑',
 'Монумент на площади Республики с фигурой Золотого человека на крылатом барсе.',
 'A monument on Republic Square topped by the Golden Man on a winged snow leopard.',
 'Отсюда стартуют многие туры по области.', 'Many regional tours start here.', 0, false, 43.2385, 76.9455, 'Монумент Независимости Алматы'),
('MONUMENT', null, 'Кызылординская область', 'Космодром Байконур', 'Baikonur Cosmodrome', '拜科努尔航天发射场',
 'Первый и крупнейший космодром в мире: отсюда в 1961 году полетел Юрий Гагарин.',
 'The world''s first and largest spaceport: Yuri Gagarin launched from here in 1961.',
 'Посещение только с организованной экскурсией и пропуском.', 'Visits only with an organised tour and a permit.', null, false, 45.965, 63.305, 'Космодром Байконур'),
('MONUMENT', null, 'Улытауская область', 'Мавзолей Жошы-хана', 'Jochi Khan Mausoleum', '术赤汗陵墓',
 'Мавзолей старшего сына Чингисхана в степи Улытау — памятник эпохи Золотой Орды.',
 'The mausoleum of Genghis Khan''s eldest son in the Ulytau steppe, a Golden Horde monument.',
 'Далеко от городов: нужен внедорожник и запас воды.', 'Far from towns: take an off-road vehicle and water.', null, false, 47.66, 67.73, 'Мавзолей Джучи-хана'),
('MONUMENT', '00000000-0000-0000-0001-000000000002', 'Акмолинская область', 'Мемориал «АЛЖИР»', 'ALZhIR Memorial', 'ALZhIR纪念馆',
 'Музей-мемориал на месте лагеря жён «изменников Родины» — память о жертвах репрессий.',
 'A memorial museum on the site of the Gulag camp for wives of "traitors to the motherland".',
 'Место памяти: ведите себя тихо и уважительно.', 'A place of remembrance: please be quiet and respectful.', 35, false, 51.03, 71.15, 'Мемориал жертв политических репрессий и тоталитаризма АЛЖИР');
