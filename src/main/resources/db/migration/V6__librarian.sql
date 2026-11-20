-- Lab 10, variant 11: a third role, ROLE_LIBRARIAN, between user and administrator.
-- A new migration, not an edit of V5: an applied migration must never change.
INSERT INTO app_user (username, password_hash) VALUES
    ('librarian', '$2a$10$b53VcvsTR3nRe3fpBTah6.lpGe9/4t65OY0ZDwB/Z2ntzzLcI.hSG');   -- librarian123

INSERT INTO user_role (user_id, role)
    SELECT id, 'USER'      FROM app_user WHERE username = 'librarian';
INSERT INTO user_role (user_id, role)
    SELECT id, 'LIBRARIAN' FROM app_user WHERE username = 'librarian';
