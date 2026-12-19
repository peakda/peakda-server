--liquibase formatted sql

--changeset peakda:20261219-010-add-plants-flower-key
ALTER TABLE plants ADD COLUMN flower_key TEXT;
ALTER TABLE plants ADD CONSTRAINT ck_plants_flower_key CHECK (
    flower_key IS NULL OR flower_key IN (
        'PLUM', 'CHERRY', 'FORSYTHIA', 'AZALEA_KR', 'AZALEA', 'CANOLA', 'TULIP',
        'HYDRANGEA', 'LOTUS', 'SUNFLOWER',
        'BUCKWHEAT', 'COSMOS', 'PINK_MUHLY', 'SILVERGRASS', 'CHRYSANTHEMUM', 'MAPLE', 'GINKGO',
        'CAMELLIA', 'CHRISTMAS_TREE',
        'DOUBLE_CHERRY', 'MAGNOLIA', 'LAVENDER', 'IRIS', 'ROSE', 'PEONY', 'DAISY', 'ICE_PLANT',
        'PURPLETOP_VERVAIN', 'TRUMPET_CREEPER', 'CRAPE_MYRTLE', 'MARIGOLD', 'SULFUR_COSMOS',
        'TATARIAN_ASTER', 'KOCHIA', 'RICE', 'COTTON', 'REED', 'PAMPAS_GRASS', 'METASEQUOIA', 'SNOW_FLOWER'
    )
);
COMMENT ON COLUMN plants.flower_key IS '꽃 태그 색 키(FlowerKey). NULL이면 collection_flower를 따른다';
--rollback ALTER TABLE plants DROP COLUMN flower_key;

--changeset peakda:20261219-010-seed-plants-flower-key
UPDATE plants p SET flower_key = v.flower_key
FROM (VALUES
    ('겹벚꽃', 'DOUBLE_CHERRY'), ('목련', 'MAGNOLIA'), ('라벤더', 'LAVENDER'), ('붓꽃', 'IRIS'),
    ('장미', 'ROSE'), ('작약꽃', 'PEONY'), ('데이지', 'DAISY'), ('송엽국', 'ICE_PLANT'),
    ('버들마편초', 'PURPLETOP_VERVAIN'), ('능소화', 'TRUMPET_CREEPER'), ('배롱나무', 'CRAPE_MYRTLE'),
    ('메리골드', 'MARIGOLD'), ('황화코스모스', 'SULFUR_COSMOS'), ('개미취', 'TATARIAN_ASTER'),
    ('댑싸리', 'KOCHIA'), ('벼', 'RICE'), ('목화', 'COTTON'), ('갈대', 'REED'), ('팜파스', 'PAMPAS_GRASS'),
    ('메타세콰이아', 'METASEQUOIA'), ('눈꽃', 'SNOW_FLOWER'), ('눈', 'SNOW_FLOWER')
) AS v(name, flower_key)
WHERE p.name = v.name AND p.flower_key IS NULL;
--rollback UPDATE plants SET flower_key = NULL;
