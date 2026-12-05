-- liquibase formatted sql

-- changeset oskartarka:1796560000000-1
ALTER TABLE cross_stitch_pattern DROP COLUMN pattern_key;
ALTER TABLE cross_stitch_pattern DROP COLUMN thumbnail_key;
ALTER TABLE cross_stitch_pattern ADD COLUMN image_media_id UUID;
ALTER TABLE cross_stitch_pattern ADD COLUMN data_media_id UUID;
ALTER TABLE cross_stitch_pattern
    ADD CONSTRAINT uc_cross_stitch_pattern_image_media UNIQUE (image_media_id);
ALTER TABLE cross_stitch_pattern
    ADD CONSTRAINT uc_cross_stitch_pattern_data_media UNIQUE (data_media_id);
ALTER TABLE cross_stitch_pattern
    ADD CONSTRAINT FK_CROSS_STITCH_PATTERN_ON_IMAGE_MEDIA FOREIGN KEY (image_media_id) REFERENCES media (id);
ALTER TABLE cross_stitch_pattern
    ADD CONSTRAINT FK_CROSS_STITCH_PATTERN_ON_DATA_MEDIA FOREIGN KEY (data_media_id) REFERENCES media (id);
