-- liquibase formatted sql

-- changeset oskartarka:1796510000000-1
UPDATE post
SET img_key = 'posts/' || img_key || '.png'
WHERE img_key IS NOT NULL
  AND img_key NOT LIKE 'posts/%';
