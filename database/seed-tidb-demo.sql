-- Demo content for the judge: five students and 24 reports, all dated inside the
-- last two weeks so the site never looks abandoned.
--
-- Run this third, after schema-tidb.sql and seed-tidb-locations.sql.
--
-- Two deliberate choices:
--   * There is no administrator here. The admin account is created on startup from
--     WEB_BOOTSTRAP_ADMIN_EMAIL and WEB_BOOTSTRAP_ADMIN_PASSWORD, so the password
--     lives in the host's environment and never in this repository.
--   * There are no rows in "matches". The app creates those when reports are scored,
--     so every score on the site is one the matching algorithm actually produced.
--
-- Dates are relative to CURDATE(), so this stays current whenever it is run.
-- Run it once against an empty database; it is not safe to run twice.

-- Five demo students. They own the seeded reports so the catalogue has owners.
-- Their password is held by the project owner and is deliberately not stored in this
-- repository. It is a PBKDF2-HMAC-SHA256 hash above, not a plain SHA-256 of a known
-- password, so knowing the hash does not give anyone a way in.
INSERT INTO users (user_id, name, email, password_hash, role, created_at) VALUES
(1,'Aditi Sharma','aditi.sharma@campus.edu','pbkdf2$310000$hHb+bCxGTBzBXD4oYtkL9A$P6oH/0wAKeg68A8qx7PsbCS+vhn6QVKIXLp8Vuk6m6k','STUDENT', NOW() - INTERVAL 30 DAY),
(2,'Rohan Verma','rohan.verma@campus.edu','pbkdf2$310000$hHb+bCxGTBzBXD4oYtkL9A$P6oH/0wAKeg68A8qx7PsbCS+vhn6QVKIXLp8Vuk6m6k','STUDENT', NOW() - INTERVAL 30 DAY),
(3,'Neha Kulkarni','neha.kulkarni@campus.edu','pbkdf2$310000$hHb+bCxGTBzBXD4oYtkL9A$P6oH/0wAKeg68A8qx7PsbCS+vhn6QVKIXLp8Vuk6m6k','STUDENT', NOW() - INTERVAL 30 DAY),
(4,'Arjun Nair','arjun.nair@campus.edu','pbkdf2$310000$hHb+bCxGTBzBXD4oYtkL9A$P6oH/0wAKeg68A8qx7PsbCS+vhn6QVKIXLp8Vuk6m6k','STUDENT', NOW() - INTERVAL 30 DAY),
(5,'Priya Menon','priya.menon@campus.edu','pbkdf2$310000$hHb+bCxGTBzBXD4oYtkL9A$P6oH/0wAKeg68A8qx7PsbCS+vhn6QVKIXLp8Vuk6m6k','STUDENT', NOW() - INTERVAL 30 DAY);

INSERT INTO items (item_id, user_id, location_id, name, category, description, item_type, item_date, status, created_at) VALUES
(1,2,1,'Black Sony Wireless Earbuds','Electronics','Charging case has a hairline scratch on the lid and one black silicone tip missing.','FOUND',CURDATE(),'ACTIVE',NOW()),
(2,3,2,'Blue Water Bottle','Accessories','Insulated steel bottle, blue with a scratched base, left on the bench by the fume hood.','FOUND',CURDATE(),'ACTIVE',NOW()),
(3,4,3,'Student ID Card','ID & Cards','Campus ID card found on a seat in the third row after the morning lecture.','FOUND',CURDATE(),'ACTIVE',NOW()),
(4,5,4,'Black Leather Wallet','Personal Belongings','Bifold wallet with a library card and a folded bus ticket inside, no cash.','FOUND',CURDATE(),'ACTIVE',NOW()),
(5,2,5,'Black Digital Watch','Accessories','Rubber strap digital sports watch, found on the bench press rack.','FOUND',CURDATE(),'ACTIVE',NOW()),
(6,3,6,'USB-C Laptop Charger','Electronics','65W black adapter with a braided cable, left plugged in at workstation 12.','FOUND',CURDATE(),'ACTIVE',NOW()),
(7,4,7,'Set of Keys with Keychain','Personal Belongings','Three keys on a blue carabiner with a small LED torch attached.','FOUND',CURDATE(),'ACTIVE',NOW()),
(8,5,1,'Calculus Textbook','Books & Stationery','Hardcover early transcendentals textbook with yellow highlighting in chapter 4.','FOUND',DATE_SUB(CURDATE(), INTERVAL 1 DAY),'ACTIVE',NOW() - INTERVAL 1 DAY),
(9,2,4,'Graphing Calculator','Electronics','Black graphing calculator with a slide-on cover, found on a cafeteria table.','FOUND',DATE_SUB(CURDATE(), INTERVAL 1 DAY),'ACTIVE',NOW() - INTERVAL 1 DAY),
(10,3,3,'Grey Hoodie','Accessories','Grey pullover hoodie size medium, left on the back row of the auditorium.','FOUND',DATE_SUB(CURDATE(), INTERVAL 2 DAY),'ACTIVE',NOW() - INTERVAL 2 DAY),
(11,4,1,'Sony WH-1000XM5 Headphones','Electronics','Silver over-ear headphones in a grey zipped case, last used in study pod 4.','LOST',DATE_SUB(CURDATE(), INTERVAL 3 DAY),'ACTIVE',NOW() - INTERVAL 3 DAY),
(12,5,2,'Stainless Steel Water Bottle','Accessories','Plain steel bottle with a dent on the cap, probably left after the afternoon lab.','LOST',DATE_SUB(CURDATE(), INTERVAL 5 DAY),'ACTIVE',NOW() - INTERVAL 5 DAY),
(13,2,3,'Campus ID Card','ID & Cards','Student ID card, lost somewhere between the auditorium and the main gate.','LOST',DATE_SUB(CURDATE(), INTERVAL 6 DAY),'ACTIVE',NOW() - INTERVAL 6 DAY),
(14,3,4,'Brown Leather Purse','Personal Belongings','Small brown purse with a zip pocket and a metro card inside.','LOST',DATE_SUB(CURDATE(), INTERVAL 2 DAY),'ACTIVE',NOW() - INTERVAL 2 DAY),
(15,4,5,'Fitness Tracker Band','Accessories','Black fitness band with a cracked screen protector, lost during basketball practice.','LOST',DATE_SUB(CURDATE(), INTERVAL 8 DAY),'ACTIVE',NOW() - INTERVAL 8 DAY),
(16,5,6,'Laptop Charger 65W','Electronics','USB-C charger with a white cable, left somewhere in the computer lab.','LOST',DATE_SUB(CURDATE(), INTERVAL 4 DAY),'ACTIVE',NOW() - INTERVAL 4 DAY),
(17,2,7,'Dorm Room Key','Personal Belongings','Single brass key on a red lanyard, lost near the administration counter.','LOST',DATE_SUB(CURDATE(), INTERVAL 9 DAY),'ACTIVE',NOW() - INTERVAL 9 DAY),
(18,3,1,'Organic Chemistry Study Guide','Books & Stationery','Paperback study guide with handwritten notes in the margins of chapter 2.','LOST',DATE_SUB(CURDATE(), INTERVAL 7 DAY),'ACTIVE',NOW() - INTERVAL 7 DAY),
(19,4,4,'Scientific Calculator','Electronics','Non-graphing scientific calculator with a solar panel strip and a worn case.','LOST',DATE_SUB(CURDATE(), INTERVAL 11 DAY),'ACTIVE',NOW() - INTERVAL 11 DAY),
(20,5,3,'Navy Blue Jacket','Accessories','Navy windcheater with a broken zip pull, lost after the evening seminar.','LOST',DATE_SUB(CURDATE(), INTERVAL 12 DAY),'ACTIVE',NOW() - INTERVAL 12 DAY),
(21,2,2,'Lab Notebook','Books & Stationery','Hardbound lab notebook with blue cover and the name written inside the front page.','LOST',DATE_SUB(CURDATE(), INTERVAL 10 DAY),'ACTIVE',NOW() - INTERVAL 10 DAY),
(22,3,5,'Gym Duffel Bag','Personal Belongings','Navy gym bag with a lifting belt and a towel inside, left in the changing room.','LOST',DATE_SUB(CURDATE(), INTERVAL 13 DAY),'ACTIVE',NOW() - INTERVAL 13 DAY),
(23,4,6,'Wireless Mouse','Electronics','Dark grey wireless mouse with a worn left click, lost in the computer lab.','LOST',DATE_SUB(CURDATE(), INTERVAL 1 DAY),'ACTIVE',NOW() - INTERVAL 1 DAY),
(24,5,1,'Prescription Glasses','Accessories','Thin black frame glasses in a brown case, lost while studying on the second floor.','LOST',DATE_SUB(CURDATE(), INTERVAL 6 DAY),'ACTIVE',NOW() - INTERVAL 6 DAY);

-- Expected after running all three files:
--   SELECT COUNT(*) FROM locations;  -> 7
--   SELECT COUNT(*) FROM users;      -> 5
--   SELECT COUNT(*) FROM items;      -> 24
--   SELECT COUNT(*) FROM users WHERE role = 'ADMIN';  -> 0  (the app creates the admin)
--   SELECT COUNT(*) FROM matches;    -> 0  (the app creates matches)
