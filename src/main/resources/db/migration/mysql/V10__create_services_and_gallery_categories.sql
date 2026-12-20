CREATE TABLE gallery_categories (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(50) NOT NULL,
    slug VARCHAR(60) NOT NULL,
    display_order INT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_gallery_categories_name UNIQUE (name),
    CONSTRAINT uk_gallery_categories_slug UNIQUE (slug)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO gallery_categories (name, slug, display_order) VALUES
('Bathroom', 'bathrooms', 1),
('Kitchen', 'kitchens', 2),
('Living Room', 'living-rooms', 3),
('Corridors & Stairs', 'steps-walkways', 4),
('Waterproofing', 'waterproofing', 5);

CREATE TABLE services (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    slug VARCHAR(50) NOT NULL,
    title VARCHAR(100) NOT NULL,
    summary VARCHAR(300),
    description TEXT NOT NULL,
    icon VARCHAR(30) NOT NULL,
    image_url TEXT,
    timeframe VARCHAR(50),
    ideal_for JSON NOT NULL,
    materials JSON NOT NULL,
    display_order INT NOT NULL DEFAULT 0,
    published BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_services_slug UNIQUE (slug)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_services_published_order ON services(published, display_order);

INSERT INTO services (slug, title, summary, description, icon, image_url, timeframe, ideal_for, materials, display_order, published) VALUES
('tiling-renovation', 'Tiling and Renovation',
 'Complete tiling and renovation services for all interior spaces with expert installation.',
 'Complete tiling and renovation services for bathrooms, kitchens, and all interior spaces. Expert installation with attention to detail and quality finishes.',
 'Grid3X3', '/tiling2.jpeg', '3-10 days',
 JSON_ARRAY('Bathroom renovations', 'Kitchen renovations', 'Floor tiling', 'Wall tiling', 'Complete home renovations'),
 JSON_ARRAY('Ceramic', 'Porcelain', 'Mosaic', 'Natural Stone', 'Large Format Tiles'), 1, TRUE),
('waterproofing', 'Waterproofing',
 'Certified waterproofing services to prevent leaks and structural damage.',
 'Certified waterproofing services to prevent leaks and structural damage. AS-3740 compliant with professional membrane application.',
 'Droplets', '/waterproofing.jpeg', '1-3 days',
 JSON_ARRAY('Bathrooms', 'Showers', 'Balconies', 'Laundries', 'Wet areas', 'Retaining walls'),
 JSON_ARRAY('Liquid Membrane', 'Sheet Membrane', 'Waterproofing Systems'), 2, TRUE),
('screeding', 'Screeding',
 'Professional floor screeding for level, smooth surfaces ready for installation.',
 'Professional floor screeding services for level, smooth surfaces ready for tiling or flooring installation. Perfect base preparation.',
 'Layers', '/bathroom1.jpeg', '1-2 days',
 JSON_ARRAY('Floor leveling', 'Base preparation', 'Uneven floor correction', 'New construction', 'Renovation projects'),
 JSON_ARRAY('Cement Screed', 'Self-Leveling Compound', 'Sand & Cement'), 3, TRUE),
('grouting', 'Grouting',
 'Expert grouting services including new installations and restoration.',
 'Expert grouting services including new installations, restoration, and maintenance. Quality grout selection and professional application.',
 'Paintbrush', '/bathroom2.jpeg', '1-2 days',
 JSON_ARRAY('New tile installations', 'Grout restoration', 'Mouldy grout replacement', 'Color matching', 'Waterproof grouting'),
 JSON_ARRAY('Cement Grout', 'Epoxy Grout', 'Sanded Grout', 'Unsanded Grout'), 4, TRUE),
('vinyl-hybrid-flooring', 'Vinyls and Hybrid Flooring',
 'Professional installation of luxury vinyl planks and hybrid flooring solutions.',
 'Professional installation of luxury vinyl planks (LVP), hybrid flooring, and vinyl tiles. Durable, waterproof, and stylish flooring solutions.',
 'Square', '/livingroom1.jpeg', '2-5 days',
 JSON_ARRAY('Living areas', 'Kitchens', 'Bathrooms', 'Bedrooms', 'Commercial spaces', 'Waterproof flooring needs'),
 JSON_ARRAY('Luxury Vinyl Planks (LVP)', 'Hybrid Flooring', 'Vinyl Tiles', 'SPC Flooring'), 5, TRUE);
