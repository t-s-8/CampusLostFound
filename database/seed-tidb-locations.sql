-- Campus locations. Run this second: items reference these rows.
-- Safe to run once against an empty database. INSERT IGNORE means running it twice
-- will not create duplicates or fail.

INSERT IGNORE INTO locations (location_id, location_name, building) VALUES
(1,'Central Library 2nd Floor Reading Room','Main Library'),
(2,'Science Block Chemistry Lab 201','Science Wing B'),
(3,'Engineering Auditorium Main Hall','Tech Complex'),
(4,'Student Cafeteria Ground Floor','Student Activity Center'),
(5,'Sports Complex Gymnasium','Athletic Arena'),
(6,'Computer Science Lab 3','IT & Software Block'),
(7,'Administrative Office Lobby','Central Admin Building');
