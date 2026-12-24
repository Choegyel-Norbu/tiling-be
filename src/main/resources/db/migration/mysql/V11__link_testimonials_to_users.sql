ALTER TABLE testimonials
    ADD COLUMN user_id BIGINT NULL,
    ADD CONSTRAINT uk_testimonials_user UNIQUE (user_id),
    ADD CONSTRAINT fk_testimonials_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL;
