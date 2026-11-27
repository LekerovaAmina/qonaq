-- Демо-данные для защиты. Все аккаунты: пароль demo1234. Телефоны и адреса — вымышленные.
-- Слоты на ближайшие 7 дней создаёт DemoSlotSeeder при запуске приложения.

insert into users (id, email, password_hash, role, full_name, language, phone, city, bio, verified) values
('00000000-0000-0000-0003-000000000001', 'li.wei@demo.kz', '$2a$10$yNPJIqdeJAzQj.qW0oG5nuk2iQIFqxofecS/AB5dgiC9duOMHnNI6', 'TOURIST', 'Li Wei', 'zh', null, null, null, true),
('00000000-0000-0000-0003-000000000002', 'anna@demo.kz', '$2a$10$yNPJIqdeJAzQj.qW0oG5nuk2iQIFqxofecS/AB5dgiC9duOMHnNI6', 'TOURIST', 'Anna Schmidt', 'en', null, null, null, true),
('00000000-0000-0000-0003-000000000010', 'aigul@demo.kz', '$2a$10$yNPJIqdeJAzQj.qW0oG5nuk2iQIFqxofecS/AB5dgiC9duOMHnNI6', 'HOST', 'Айгуль Сапарова', 'ru', '+7 700 000 0010', 'Алматы',
 'Мама троих детей, готовлю бешбармак по рецепту бабушки. Говорю по-русски и по-казахски, немного по-английски.', true),
('00000000-0000-0000-0003-000000000011', 'zhanar@demo.kz', '$2a$10$yNPJIqdeJAzQj.qW0oG5nuk2iQIFqxofecS/AB5dgiC9duOMHnNI6', 'HOST', 'Жанар Омарова', 'ru', '+7 700 000 0011', 'Астана',
 'Учитель музыки. После ужина играем на домбре и учим гостей нескольким аккордам.', true),
('00000000-0000-0000-0003-000000000012', 'saule@demo.kz', '$2a$10$yNPJIqdeJAzQj.qW0oG5nuk2iQIFqxofecS/AB5dgiC9duOMHnNI6', 'HOST', 'Сауле Касымова', 'kk', '+7 700 000 0012', 'аул Саты',
 'Живу в ауле Саты рядом с Кольсаем. Принимаю туристов после похода к озёрам.', true),
('00000000-0000-0000-0003-000000000020', 'erlan@demo.kz', '$2a$10$yNPJIqdeJAzQj.qW0oG5nuk2iQIFqxofecS/AB5dgiC9duOMHnNI6', 'GUIDE', 'Ерлан Абенов', 'ru', '+7 700 000 0020', 'Алматы',
 'Гид по горам Алматинской области 8 лет. Вожу группы на Кольсай, Каинды и Чарын.', true),
('00000000-0000-0000-0003-000000000030', 'newhost@demo.kz', '$2a$10$yNPJIqdeJAzQj.qW0oG5nuk2iQIFqxofecS/AB5dgiC9duOMHnNI6', 'HOST', 'Дана Нурланова', 'ru', '+7 700 000 0030', 'Шымкент',
 'Хочу принимать гостей у себя дома в Шымкенте.', false),
('00000000-0000-0000-0003-000000000099', 'admin@demo.kz', '$2a$10$yNPJIqdeJAzQj.qW0oG5nuk2iQIFqxofecS/AB5dgiC9duOMHnNI6', 'ADMIN', 'Администратор Qonaq', 'ru', null, null, null, true);

-- ---------- Ужины и мастер-классы ----------
insert into experiences (id, owner_id, type, title, title_en, description, description_en, city, lat, lng, meeting_point,
                         price_per_guest_tiyn, max_guests, duration_min, languages, includes, park_id) values
('00000000-0000-0000-0004-000000000001', '00000000-0000-0000-0003-000000000010', 'HOME_DINNER',
 'Бешбармак в семье Айгуль', 'Beshbarmak with Aigul''s family',
 'Настоящий домашний ужин: вместе раскатываем тесто, слушаем истории о казахских традициях и пьём чай с молоком.',
 'A real home dinner: we roll the dough together, share stories about Kazakh traditions and drink tea with milk.',
 'Алматы', 43.215, 76.905, 'мкр. Орбита-1, дом 12, кв. 5 (демо-адрес)',
 1000000, 6, 180, 'ru,kk,en', 'Бешбармак, баурсаки, салат, чай с молоком, курт', null),
('00000000-0000-0000-0004-000000000002', '00000000-0000-0000-0003-000000000010', 'MASTERCLASS',
 'Баурсаки своими руками', 'Make your own baursaks',
 'Мастер-класс на 2 часа: замешиваем тесто, жарим баурсаки и забираем их с собой.',
 'A 2-hour class: knead the dough, fry baursaks and take them home.',
 'Алматы', 43.215, 76.905, 'мкр. Орбита-1, дом 12, кв. 5 (демо-адрес)',
 600000, 8, 120, 'ru,kk', 'Все продукты, фартук, баурсаки с собой', null),
('00000000-0000-0000-0004-000000000003', '00000000-0000-0000-0003-000000000011', 'HOME_DINNER',
 'Ужин и домбра у Жанар', 'Dinner and dombra with Zhanar',
 'Домашний ужин в Астане, после — короткий урок игры на домбре.',
 'A home dinner in Astana followed by a short dombra lesson.',
 'Астана', 51.150, 71.420, 'ул. Кенесары, дом 40, кв. 18 (демо-адрес)',
 1200000, 8, 180, 'ru,kk', 'Ужин из трёх блюд, чай, урок домбры', null),
('00000000-0000-0000-0004-000000000004', '00000000-0000-0000-0003-000000000012', 'HOME_DINNER',
 'Ужин в ауле Саты после Кольсая', 'Dinner in Saty village after Kolsai',
 'Тёплый ужин в деревенском доме у подножия гор: кеспе, баурсаки, свежий каймак.',
 'A warm dinner in a village house at the foot of the mountains: kespe noodles, baursaks, fresh kaymak.',
 'Саты', 42.920, 78.400, 'аул Саты, ул. Центральная, дом 7 (демо-адрес)',
 800000, 12, 120, 'kk,ru', 'Ужин, чай, каймак', '00000000-0000-0000-0002-000000000001');

-- ---------- Туры ----------
insert into experiences (id, owner_id, type, title, title_en, description, description_en, city, lat, lng, meeting_point,
                         price_per_guest_tiyn, max_guests, duration_min, languages, includes, park_id) values
('00000000-0000-0000-0004-000000000010', '00000000-0000-0000-0003-000000000020', 'TOUR',
 'Кольсай + Каинды + ужин в ауле Саты', 'Kolsai + Kaindy + dinner in Saty village',
 'Однодневный тур: озеро Каинды с затопленным лесом, первое Кольсайское озеро и ужин у местной семьи.',
 'A one-day tour: Kaindy Lake with its sunken forest, the first Kolsai lake and dinner with a local family.',
 'Алматы', 43.238, 76.945, 'Площадь Республики, у монумента Независимости, 07:00',
 3500000, 10, 960, 'ru,en', 'Внедорожник, гид, входные билеты в нацпарк, ужин', '00000000-0000-0000-0002-000000000001'),
('00000000-0000-0000-0004-000000000011', '00000000-0000-0000-0003-000000000020', 'TOUR',
 'Чарынский каньон: Долина замков', 'Charyn Canyon: Valley of Castles',
 'Прогулка по дну каньона до реки Чарын, остановки у лучших смотровых.',
 'A walk along the canyon floor to the Charyn River with stops at the best viewpoints.',
 'Алматы', 43.238, 76.945, 'Площадь Республики, у монумента Независимости, 07:00',
 2500000, 12, 600, 'ru,en', 'Транспорт, гид, вода, входные билеты', '00000000-0000-0000-0002-000000000002'),
('00000000-0000-0000-0004-000000000012', '00000000-0000-0000-0003-000000000020', 'TOUR',
 'Большое Алматинское озеро на закате', 'Big Almaty Lake at sunset',
 'Короткая поездка в горы: озеро, смотровая и чай из термоса на закате.',
 'A short mountain trip: the lake, a viewpoint and thermos tea at sunset.',
 'Алматы', 43.238, 76.945, 'Площадь Республики, у монумента Независимости, 15:00',
 1500000, 8, 300, 'ru,en', 'Транспорт, гид, чай', '00000000-0000-0000-0002-000000000003');

-- ---------- Маршруты туров ----------
insert into tour_stops (experience_id, order_no, title, title_en, lat, lng, place_id, linked_experience_id) values
('00000000-0000-0000-0004-000000000010', 1, 'Сбор в Алматы', 'Meet in Almaty', 43.238, 76.945, null, null),
('00000000-0000-0000-0004-000000000010', 2, 'Озеро Каинды', 'Kaindy Lake', 42.985, 78.466, (select id from places where name_en = 'Kaindy Lake'), null),
('00000000-0000-0000-0004-000000000010', 3, 'Первое Кольсайское озеро', 'First Kolsai Lake', 42.993, 78.325, (select id from places where name_en = 'Kolsai Lakes'), null),
('00000000-0000-0000-0004-000000000010', 4, 'Ужин в ауле Саты', 'Dinner in Saty village', 42.920, 78.400, null, '00000000-0000-0000-0004-000000000004'),
('00000000-0000-0000-0004-000000000010', 5, 'Возвращение в Алматы', 'Back to Almaty', 43.238, 76.945, null, null),

('00000000-0000-0000-0004-000000000011', 1, 'Сбор в Алматы', 'Meet in Almaty', 43.238, 76.945, null, null),
('00000000-0000-0000-0004-000000000011', 2, 'Долина замков', 'Valley of Castles', 43.355, 79.080, (select id from places where name_en = 'Charyn Canyon'), null),
('00000000-0000-0000-0004-000000000011', 3, 'Река Чарын', 'Charyn River', 43.340, 79.090, null, null),
('00000000-0000-0000-0004-000000000011', 4, 'Возвращение в Алматы', 'Back to Almaty', 43.238, 76.945, null, null),

('00000000-0000-0000-0004-000000000012', 1, 'Сбор в Алматы', 'Meet in Almaty', 43.238, 76.945, null, null),
('00000000-0000-0000-0004-000000000012', 2, 'Большое Алматинское озеро', 'Big Almaty Lake', 43.051, 76.985, (select id from places where name_en = 'Big Almaty Lake'), null),
('00000000-0000-0000-0004-000000000012', 3, 'Возвращение в Алматы', 'Back to Almaty', 43.238, 76.945, null, null);
