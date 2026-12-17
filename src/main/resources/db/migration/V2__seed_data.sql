CREATE EXTENSION IF NOT EXISTS pgcrypto;

-- Categories (wireframe sidebar)
INSERT INTO categories (name, sort_order) VALUES
('Romance',1),('Mystery',2),('Science Fiction',3),('Fantasy',4),('Historical',5),
('Biography',6),('Self-Help',7),('Memoir',8),('Travel',9),('Cooking',10),
('Children''s',11),('Young Adult',12),('Comics & Graphic Novels',13),('Poetry',14),
('Drama',15),('Science',16),('Philosophy',17),('Religion',18),('Language Learning',19);

INSERT INTO authors (name, bio, photo_url) VALUES
('Arjun Patel','Arjun Patel writes practical guides on focus and deliberate work.','https://images.bookworm.example/authors/arjun-patel.jpg'),
('Raj Patel','Raj Patel is an educator who writes about learning and mastery.','https://images.bookworm.example/authors/raj-patel.jpg'),
('James Wright','James Wright is a coach and speaker focused on goal setting.','https://images.bookworm.example/authors/james-wright.jpg'),
('James Adams','James Adams writes atmospheric mysteries and horror.','https://images.bookworm.example/authors/james-adams.jpg'),
('Jessica Martin','Jessica Martin is a romance novelist.','https://images.bookworm.example/authors/jessica-martin.jpg'),
('Laura Mitchell','Laura Mitchell writes science fiction about humanity''s future.','https://images.bookworm.example/authors/laura-mitchell.jpg'),
('Daniel Reed','Daniel Reed is a writer, minimalist, and productivity expert based in San Francisco. With a passion for intentional living, Daniel has dedicated his career to helping individuals simplify their lives and find clarity, creativity, and lasting joy.','https://images.bookworm.example/authors/daniel-reed.jpg'),
('Clara Nelson','Clara Nelson writes gothic fiction and supernatural thrillers.','https://images.bookworm.example/authors/clara-nelson.jpg'),
('Emily Parker','Emily Parker writes warm stories for young readers.','https://images.bookworm.example/authors/emily-parker.jpg'),
('Priya Sharma','Priya Sharma is a food writer and travel memoirist.','https://images.bookworm.example/authors/priya-sharma.jpg');

INSERT INTO publishers (name) VALUES ('ABC Publishers'),('Horizon Books'),('Lotus House'),('Nimbus Press');

INSERT INTO tags (name) VALUES
('Non-fiction'),('Self-Help'),('Fiction'),('Thriller'),('Horror'),('Romance'),('Drama'),
('Mystery'),('Sci-Fi'),('Children'),('Fantasy'),('Historical'),('Travel'),('Cooking'),('Memoir');

-- Books
WITH src (isbn, title, description, format, price, stock, sold, days_ago, delivery_days, category, author, publisher) AS (
VALUES
('9780000000001','The Art of Focus','Practical guide to mastering focus and boosting productivity every day.','PAPERBACK',399,50,420,400,3,'Self-Help','Arjun Patel','ABC Publishers'),
('9780000000002','The Art of Learning','Master the mind-set and methods for effective lifelong learning.','PAPERBACK',259,40,380,380,3,'Self-Help','Raj Patel','ABC Publishers'),
('9780000000003','The Path to Success','A practical guide to achieving goals with clarity and confidence.','PAPERBACK',359,45,350,350,3,'Self-Help','James Wright','ABC Publishers'),
('9780000000004','The Midnight Hour','A gripping tale of a journey to the shadows of a forgotten past.','HARDCOVER',299,30,300,300,4,'Mystery','James Adams','Horizon Books'),
('9780000000005','Beneath the Stars','A heartwarming tale of love under open skies.','HARDCOVER',499,25,290,320,4,'Romance','Jessica Martin','Lotus House'),
('9780000000006','The Final Frontier','A mission to space that could change humanity forever.','PAPERBACK',359,35,270,290,3,'Science Fiction','Laura Mitchell','Nimbus Press'),
('9780000000007','Joy of Minimalism','Declutter your life to uncover peace, clarity, and joy.','PAPERBACK',149,60,149,10,3,'Self-Help','Daniel Reed','ABC Publishers'),
('9780000000008','The Vanishing House','A chilling mystery about a house that disappears.','EBOOK',99,999,60,12,1,'Mystery','Clara Nelson','Horizon Books'),
('9780000000009','The Lost Kitten','A heartwarming story of courage, friendship and feline adventure.','HARDCOVER',339,20,40,8,4,'Children''s','Emily Parker','Lotus House'),
('9780000000010','Mindful Mornings','Build a calm, productive morning routine.','PAPERBACK',229,40,120,200,3,'Self-Help','Daniel Reed','ABC Publishers'),
('9780000000011','Deep Work Habits','Habits that make deep, distraction-free work possible.','PAPERBACK',319,30,210,260,3,'Self-Help','Arjun Patel','Nimbus Press'),
('9780000000012','Hearts in Monsoon','A love story set against a rainy season in Kerala.','PAPERBACK',249,45,180,150,3,'Romance','Jessica Martin','Lotus House'),
('9780000000013','Letters to Anna','An epistolary romance across two continents.','EBOOK',129,999,95,40,1,'Romance','Jessica Martin','Lotus House'),
('9780000000014','The Silent Witness','A detective untangles a decades-old cold case.','PAPERBACK',279,35,240,220,3,'Mystery','James Adams','Horizon Books'),
('9780000000015','Shadows of Harbor Lane','A small-town mystery with a dark secret.','PAPERBACK',269,28,130,100,3,'Mystery','Clara Nelson','Horizon Books'),
('9780000000016','Orbit Zero','Survival aboard a failing orbital station.','PAPERBACK',349,32,190,180,3,'Science Fiction','Laura Mitchell','Nimbus Press'),
('9780000000017','Echoes of Andromeda','First contact changes everything.','HARDCOVER',449,18,160,90,4,'Science Fiction','Laura Mitchell','Nimbus Press'),
('9780000000018','The Dragon''s Ledger','A bookkeeper discovers a dragon''s secret accounts.','HARDCOVER',429,22,205,75,4,'Fantasy','Clara Nelson','Nimbus Press'),
('9780000000019','Kingdom of Ash','An epic war for a crumbling throne.','PAPERBACK',379,26,175,60,3,'Fantasy','Emily Parker','Nimbus Press'),
('9780000000020','The Last Maharaja','A sweeping historical saga of a fading royal dynasty.','HARDCOVER',549,15,140,300,5,'Historical','Priya Sharma','Horizon Books'),
('9780000000021','Salt Road','Merchants and empires along an ancient trade route.','PAPERBACK',329,24,85,170,3,'Historical','Priya Sharma','Horizon Books'),
('9780000000022','A Life Unfolded','The candid biography of a self-made entrepreneur.','HARDCOVER',599,12,110,210,5,'Biography','James Wright','ABC Publishers'),
('9780000000023','Roads I Never Took','A heartfelt memoir about paths chosen and lost.','PAPERBACK',289,30,70,130,3,'Memoir','Priya Sharma','Lotus House'),
('9780000000024','Backpacking the Himalaya','A traveller''s guide and diary from the high Himalaya.','PAPERBACK',399,20,98,110,4,'Travel','Priya Sharma','Lotus House'),
('9780000000025','Spice & Soul','Home recipes from across India.','HARDCOVER',649,14,155,95,5,'Cooking','Priya Sharma','Lotus House'),
('9780000000026','Bedtime Tales of the Forest','Gentle bedtime stories for little ones.','HARDCOVER',199,50,230,250,3,'Children''s','Emily Parker','Lotus House'),
('9780000000027','Verses of Rain','A collection of contemporary poems.','PAPERBACK',179,40,45,160,3,'Poetry','Jessica Martin','Lotus House'),
('9780000000028','The Curtain Falls','A drama of ambition on a Mumbai stage.','PAPERBACK',259,22,65,140,3,'Drama','Clara Nelson','Horizon Books'),
('9780000000029','Cosmos Simplified','Modern science explained without the jargon.','PAPERBACK',379,27,120,120,3,'Science','Laura Mitchell','Nimbus Press'),
('9780000000030','Thinking Clearly','An accessible introduction to practical philosophy.','PAPERBACK',299,33,105,70,3,'Philosophy','Raj Patel','ABC Publishers')
)
INSERT INTO books (isbn, title, description, about, cover_image_url, back_cover_image_url, language, format, price, stock,
                   copies_sold, published_date, delivery_days, category_id, author_id, publisher_id)
SELECT s.isbn, s.title, s.description, s.description,
       'https://images.bookworm.example/covers/' || s.isbn || '.jpg',
       'https://images.bookworm.example/covers/' || s.isbn || '-back.jpg',
       'English', s.format, s.price, s.stock, s.sold, (CURRENT_DATE - s.days_ago), s.delivery_days,
       c.id, a.id, p.id
FROM src s
JOIN categories c ON c.name = s.category
JOIN authors a ON a.name = s.author
JOIN publishers p ON p.name = s.publisher;

-- Hindi edition so the language filter has data
UPDATE books SET language = 'Hindi' WHERE isbn IN ('9780000000012','9780000000026');

INSERT INTO book_tags (book_id, tag_id)
SELECT b.id, t.id FROM (VALUES
('9780000000001','Non-fiction'),('9780000000001','Self-Help'),
('9780000000002','Non-fiction'),('9780000000002','Self-Help'),
('9780000000003','Non-fiction'),('9780000000003','Self-Help'),
('9780000000004','Fiction'),('9780000000004','Thriller'),('9780000000004','Horror'),
('9780000000005','Fiction'),('9780000000005','Romance'),('9780000000005','Drama'),
('9780000000006','Fiction'),('9780000000006','Sci-Fi'),('9780000000006','Thriller'),
('9780000000007','Non-fiction'),('9780000000007','Self-Help'),
('9780000000008','Fiction'),('9780000000008','Mystery'),('9780000000008','Horror'),
('9780000000009','Fiction'),('9780000000009','Children'),
('9780000000010','Non-fiction'),('9780000000010','Self-Help'),
('9780000000011','Non-fiction'),('9780000000011','Self-Help'),
('9780000000012','Fiction'),('9780000000012','Romance'),
('9780000000013','Fiction'),('9780000000013','Romance'),('9780000000013','Drama'),
('9780000000014','Fiction'),('9780000000014','Mystery'),('9780000000014','Thriller'),
('9780000000015','Fiction'),('9780000000015','Mystery'),
('9780000000016','Fiction'),('9780000000016','Sci-Fi'),('9780000000016','Thriller'),
('9780000000017','Fiction'),('9780000000017','Sci-Fi'),
('9780000000018','Fiction'),('9780000000018','Fantasy'),
('9780000000019','Fiction'),('9780000000019','Fantasy'),('9780000000019','Drama'),
('9780000000020','Fiction'),('9780000000020','Historical'),
('9780000000021','Non-fiction'),('9780000000021','Historical'),
('9780000000022','Non-fiction'),('9780000000022','Memoir'),
('9780000000023','Non-fiction'),('9780000000023','Memoir'),
('9780000000024','Non-fiction'),('9780000000024','Travel'),
('9780000000025','Non-fiction'),('9780000000025','Cooking'),
('9780000000026','Fiction'),('9780000000026','Children'),
('9780000000027','Fiction'),('9780000000027','Romance'),
('9780000000028','Fiction'),('9780000000028','Drama'),
('9780000000029','Non-fiction'),
('9780000000030','Non-fiction')
) AS m(isbn, tag)
JOIN books b ON b.isbn = m.isbn
JOIN tags t ON t.name = m.tag;

INSERT INTO coupons (code, discount_type, discount_value, min_order_value, max_discount, expires_at, active) VALUES
('WELCOME10','PERCENTAGE',10,200,150,now() + interval '5 years',TRUE),
('FLAT50','FLAT',50,300,NULL,now() + interval '5 years',TRUE),
('BIGREAD15','PERCENTAGE',15,800,300,now() + interval '5 years',TRUE);

-- Admin: admin@bookworm.com / Admin@123   Demo customer: demo@bookworm.com / Demo@1234
INSERT INTO users (email, password_hash, first_name, last_name, phone, role) VALUES
('admin@bookworm.com', crypt('Admin@123', gen_salt('bf', 10)), 'Book', 'Admin', '+919000000001', 'ADMIN'),
('demo@bookworm.com',  crypt('Demo@1234', gen_salt('bf', 10)), 'Demo', 'Customer', '+919000000002', 'CUSTOMER');

INSERT INTO addresses (user_id, first_name, last_name, line1, line2, email, city, state, pin_code, country, phone, is_default)
SELECT id, 'Demo', 'Customer', '12 MG Road', 'Near City Park', 'demo@bookworm.com', 'Bengaluru', 'Karnataka', '560001', 'India', '+919000000002', TRUE
FROM users WHERE email = 'demo@bookworm.com';

INSERT INTO gift_points_ledger (user_id, points, type, note)
SELECT id, 200, 'EARNED', 'Welcome bonus' FROM users WHERE email = 'demo@bookworm.com';
