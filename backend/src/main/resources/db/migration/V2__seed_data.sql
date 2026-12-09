-- Every demo user has the password: password
INSERT INTO users (full_name, email, password_hash, role) VALUES
 ('Admin User',   'admin@fullsquad.hu', '$2a$10$HUVcPp9HAsdGKJRe6fu03uM.I6ZgH5YhZLHl8bz.hRxNB1CofuXMG', 'ADMIN'),
 ('Alp Arikan',   'alp@fullsquad.hu',   '$2a$10$HUVcPp9HAsdGKJRe6fu03uM.I6ZgH5YhZLHl8bz.hRxNB1CofuXMG', 'PLAYER'),
 ('Bence Kovacs', 'bence@fullsquad.hu', '$2a$10$HUVcPp9HAsdGKJRe6fu03uM.I6ZgH5YhZLHl8bz.hRxNB1CofuXMG', 'PLAYER'),
 ('Dora Nagy',    'dora@fullsquad.hu',  '$2a$10$HUVcPp9HAsdGKJRe6fu03uM.I6ZgH5YhZLHl8bz.hRxNB1CofuXMG', 'PLAYER');

INSERT INTO facilities (name, address, opens_at, closes_at) VALUES
 ('Corvin Sport Center', 'Budapest, Futo utca 37', '08:00', '23:00'),
 ('Buda Arena',          'Budapest, Hegyalja ut 12', '09:00', '22:00');

INSERT INTO features (name) VALUES ('Indoor'), ('Floodlights'), ('Showers'), ('Parking');

INSERT INTO pitches (facility_id, name, format, price_per_hour, active) VALUES
 (1, 'Pitch A', 'FIVE',  18000.00, TRUE),
 (1, 'Pitch B', 'SEVEN', 28000.00, TRUE),
 (2, 'Indoor 1', 'SIX',  24000.00, TRUE);

INSERT INTO pitch_features (pitch_id, feature_id) VALUES
 (1, 2), (1, 4), (2, 2), (2, 3), (2, 4), (3, 1), (3, 3);
