CREATE TABLE gallery_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(200) NOT NULL,
    category VARCHAR(50) NOT NULL,
    description TEXT,
    image_url TEXT NOT NULL,
    video_url TEXT,
    video_length VARCHAR(20),
    width INT NOT NULL,
    height INT NOT NULL,
    display_order INT NOT NULL DEFAULT 0,
    published BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE team_members (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    role VARCHAR(120) NOT NULL,
    bio TEXT,
    photo_url TEXT NOT NULL,
    display_order INT NOT NULL DEFAULT 0,
    published BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE testimonials (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    author_name VARCHAR(120) NOT NULL,
    location VARCHAR(120),
    quote TEXT NOT NULL,
    rating INT NOT NULL DEFAULT 5,
    photo_url TEXT,
    display_order INT NOT NULL DEFAULT 0,
    published BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT chk_testimonials_rating CHECK (rating BETWEEN 1 AND 5)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE site_settings (
    setting_key VARCHAR(50) PRIMARY KEY,
    setting_value TEXT,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_gallery_published_order ON gallery_items(published, display_order);
CREATE INDEX idx_team_published_order ON team_members(published, display_order);
CREATE INDEX idx_testimonials_published_order ON testimonials(published, display_order);


INSERT INTO gallery_items (title, category, description, image_url, video_url, video_length, width, height, display_order, published) VALUES
('Green herringbone, spacers still in', 'Bathroom', 'Set out around the window and the tap points. The spacers come out before grouting.', '/bathroom3.jpeg', NULL, NULL, 1600, 1200, 1, TRUE),
('Marble-look floor', 'Living Room', 'Large gloss tiles with thin joints, so the veining reads across the whole room.', '/livingroom.jpeg', NULL, NULL, 1200, 1600, 2, TRUE),
('Marble-look splashback', 'Kitchen', 'Full-height pieces between bench and cupboards, with clips still holding the joins level.', '/ktchen&splashback.jpeg', NULL, NULL, 2048, 1536, 3, TRUE),
('Outdoor walkway, along the glass', 'Corridors & Stairs', 'The same kind of run, cut to follow the window line and the drain.', '/corridors2.jpeg', NULL, NULL, 1536, 2048, 4, TRUE),
('Shower base with the membrane on', 'Waterproofing', 'The blue layer is the waterproofing. It gets tiled over, so this is the only time you see it.', '/waterproofing1.jpeg', NULL, NULL, 1600, 1200, 5, TRUE),
('Screeding by hand', 'Waterproofing', 'Trowelling an outdoor screed flat before it sets.', '/clip-screeding.jpeg', 'https://mj2duw9tdo.ufs.sh/f/BgASbCYvfENuHFLy6MlLA2X1PZpQ3uF8kr6aUo0NICvVyOeE', '0:27', 848, 480, 6, TRUE),
('Walk-in shower', 'Bathroom', 'The same white tile carried across the floor, up the shower walls and around the dividing wall.', '/bathroom4.jpeg', NULL, NULL, 1200, 1600, 7, TRUE),
('Dark stone-look steps', 'Corridors & Stairs', 'Levelling clips hold the tiles flush while the adhesive sets.', '/corridors.jpeg', NULL, NULL, 2048, 1536, 8, TRUE),
('Tiled bathroom with a strip drain', 'Bathroom', 'Floor, walls and window reveal, walked through in one take.', '/clip-bathroom.jpeg', 'https://mj2duw9tdo.ufs.sh/f/BgASbCYvfENuVNwKnZrzDiOQq2J7SCp5LuB6dxg4WPNRbTKs', '0:24', 480, 848, 9, TRUE),
('Stone-look floor, ready for fit-out', 'Living Room', 'Grey stone-look tile laid wall to wall, with the services still to be connected.', '/livingroom3.jpeg', NULL, NULL, 1600, 1200, 10, TRUE),
('Marble-look floor, from the doorway', 'Living Room', 'The same floor from further back, while the rest of the room was still being put together.', '/livingroom1.jpeg', NULL, NULL, 1600, 1200, 11, TRUE),
('Membrane around a floor waste', 'Waterproofing', 'Waterproofing taken down into the recess around the drain, before the grate goes in.', '/waterproofing.jpeg', NULL, NULL, 1200, 1600, 12, TRUE),
('Splashback around a window', 'Kitchen', 'Marble-look pieces cut in around the window and down to the bench.', '/clip-splashback.jpeg', 'https://mj2duw9tdo.ufs.sh/f/BgASbCYvfENudB8EgeZcbpMF6hwnt0PKvBoeL1imS3RXjrgy', '0:21', 480, 848, 13, TRUE),
('White tile on the diagonal', 'Bathroom', 'Small white squares laid corner to corner across the whole floor, vanity and shower included.', '/bathroom1.jpeg', NULL, NULL, 1600, 1200, 14, TRUE),
('Outdoor walkway', 'Corridors & Stairs', 'Large grey tiles laid along the side of the house, with the windows still masked.', '/corridors1.jpeg', NULL, NULL, 1536, 2048, 15, TRUE),
('Wave-texture wall tile', 'Living Room', 'Textured white tile on the wall, meeting a stone-look floor.', '/livingroom2.jpeg', NULL, NULL, 1600, 900, 16, TRUE),
('Fresh floor screed', 'Waterproofing', 'The base that sets the level and the fall before any tile goes down.', '/screeding.jpeg', NULL, NULL, 1536, 2048, 17, TRUE),
('Shower membrane, up close', 'Waterproofing', 'A slow look over the coated shower base, with the edges still taped off.', '/clip-membrane.jpeg', 'https://mj2duw9tdo.ufs.sh/f/BgASbCYvfENuUVcwkdLsOEefHAPda8cKo2nuRbytjVBxZF0T', '0:16', 480, 848, 18, TRUE),
('Straight border, diagonal field', 'Bathroom', 'A two-tile border frames the wall before the pattern turns to 45 degrees.', '/bathroom2.jpeg', NULL, NULL, 1200, 1600, 19, TRUE);

INSERT INTO team_members (name, role, bio, photo_url, display_order, published) VALUES
('Rinchen Dorji', 'Lead Tiler', 'Lead tiler with extensive hands-on experience across residential and commercial projects.', '/leadtiler.jpeg', 1, TRUE),
('Tandin Norbu', 'Tiler', 'Detail-focused tiler specialising in waterproofing and precise finishes.', '/leadtiling1.jpeg', 2, TRUE),
('Tshering', 'Tiler', 'Experienced tiler dedicated to clean lines and durable workmanship.', '/tiling1.jpeg', 3, TRUE);

INSERT INTO testimonials (author_name, location, quote, rating, photo_url, display_order, published) VALUES
('Sarah M.', 'Bondi Junction', 'Foskong transformed our outdated bathroom into a masterpiece. The team was professional, punctual, and the finish is flawless.', 5, 'https://images.unsplash.com/photo-1494790108377-be9c29b29330?w=150&h=150&fit=crop&crop=face', 1, TRUE),
('David K.', 'Parramatta', 'Great experience from quote to completion. They re-tiled our kitchen splashback and it looks amazing. Highly recommend.', 5, 'https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=150&h=150&fit=crop&crop=face', 2, TRUE),
('Emily R.', 'Cronulla', 'Honest and reliable. Fixed a waterproofing issue another tiler left behind. Saved us thousands in potential damage.', 5, 'https://images.unsplash.com/photo-1438761681033-6461ffad8d80?w=150&h=150&fit=crop&crop=face', 3, TRUE),
('Michael T.', 'Manly', 'The outdoor tiling work is incredible. Our pool area looks like a resort. Worth every penny!', 5, 'https://images.unsplash.com/photo-1500648767791-00dcc994a43e?w=150&h=150&fit=crop&crop=face', 4, TRUE),
('Jennifer L.', 'Surry Hills', 'If I could give 11 stars, I''d give 12. Best tiling service in Perth, hands down.', 5, 'https://images.unsplash.com/photo-1544005313-94ddf0286df2?w=150&h=150&fit=crop&crop=face', 5, TRUE),
('Robert P.', 'North Perth', 'SO SO SO HAPPY WE FOUND YOU GUYS!!!! I''d bet you''ve saved me 100 hours so far. Professional and efficient!', 5, 'https://images.unsplash.com/photo-1472099645785-5658abf4ff4e?w=150&h=150&fit=crop&crop=face', 6, TRUE),
('Lisa W.', 'Paddington', 'Took some convincing, but now that we''re using Foskong, we''re never going back. Quality work every time.', 5, 'https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=150&h=150&fit=crop&crop=face', 7, TRUE),
('James H.', 'Chatswood', 'The efficiency gains we''ve seen with Foskong are off the charts! They completed our renovation ahead of schedule.', 5, 'https://images.unsplash.com/photo-1506794778202-cad84cf45f1d?w=150&h=150&fit=crop&crop=face', 8, TRUE),
('Maria G.', 'Coogee', 'It''s just the best. Period. Flawless workmanship and amazing attention to detail.', 5, 'https://images.unsplash.com/photo-1488426862026-3ee34a7d66df?w=150&h=150&fit=crop&crop=face', 9, TRUE),
('Peter S.', 'Mosman', 'I switched to Foskong 2 years ago and never looked back. Consistent quality and reliability.', 5, 'https://images.unsplash.com/photo-1507591064344-4c6ce005b128?w=150&h=150&fit=crop&crop=face', 10, TRUE),
('Amanda C.', 'Double Bay', 'I''ve been searching for a solution like Foskong for YEARS. So glad I finally found one!', 5, 'https://images.unsplash.com/photo-1517841905240-472988babdf9?w=150&h=150&fit=crop&crop=face', 11, TRUE),
('Daniel M.', 'Randwick', 'It''s so simple and intuitive, we got our project started in 10 minutes. Great communication throughout!', 5, 'https://images.unsplash.com/photo-1519085360753-af0119f7cbe7?w=150&h=150&fit=crop&crop=face', 12, TRUE),
('Sophie K.', 'Balmain', 'Foskong''s customer support is unparalleled. They''re always there when we need them.', 5, 'https://images.unsplash.com/photo-1487412720507-e7ab37603c6f?w=150&h=150&fit=crop&crop=face', 13, TRUE),
('Tom R.', 'Newtown', 'The efficiency gains we''ve seen since implementing Foskong are off the charts!', 5, 'https://images.unsplash.com/photo-1506277886164-e25aa3f4ef7f?w=150&h=150&fit=crop&crop=face', 14, TRUE),
('Emma D.', 'Glebe', 'Foskong has revolutionized how we handle our renovation projects. It''s a game-changer!', 5, 'https://images.unsplash.com/photo-1508214751196-bcfd4ca60f91?w=150&h=150&fit=crop&crop=face', 15, TRUE),
('Chris B.', 'Leichhardt', 'The scalability of Foskong''s solution is impressive. It grows with our business seamlessly.', 5, 'https://images.unsplash.com/photo-1539571696357-5a69c17a67c6?w=150&h=150&fit=crop&crop=face', 16, TRUE),
('Nicole F.', 'Camperdown', 'I appreciate how Foskong continually innovates. They''re always one step ahead.', 5, 'https://images.unsplash.com/photo-1487412720507-e7ab37603c6f?w=150&h=150&fit=crop&crop=face', 17, TRUE),
('Mark J.', 'Annandale', 'The ROI we''ve seen with Foskong is incredible. It''s paid for itself many times over.', 5, 'https://images.unsplash.com/photo-1506863530036-1efeddceb993?w=150&h=150&fit=crop&crop=face', 18, TRUE),
('Rachel T.', 'Marrickville', 'Foskong''s platform is so robust, yet easy to use. It''s the perfect balance of quality and service.', 5, 'https://images.unsplash.com/photo-1531746020798-e6953c6e8e04?w=150&h=150&fit=crop&crop=face', 19, TRUE),
('Alex N.', 'Enmore', 'We''ve tried many solutions, but Foskong stands out in terms of reliability and performance.', 5, 'https://images.unsplash.com/photo-1502823403499-6ccfcf4fb453?w=150&h=150&fit=crop&crop=face', 20, TRUE);

INSERT INTO site_settings (setting_key, setting_value) VALUES
('phone', '0451 270 951'),
('email', 'drdrinchhendorji@gmail.com'),
('address', 'Perth Western Australia'),
('licence_number', '123456C'),
('abn', '12 345 678 901'),
('hours_weekdays', 'Monday - Friday: 7:00 AM - 5:00 PM'),
('hours_saturday', 'Saturday: 8:00 AM - 1:00 PM'),
('hours_sunday', 'Sunday: Closed'),
('facebook_url', ''),
('instagram_url', '');
