--liquibase formatted sql

--changeset peakda:20261202-001-add-plants-collection-flower
ALTER TABLE plants ADD COLUMN collection_flower TEXT;
ALTER TABLE plants ADD CONSTRAINT ck_plants_collection_flower CHECK (
    collection_flower IS NULL OR collection_flower IN (
        'PLUM', 'CHERRY', 'FORSYTHIA', 'AZALEA_KR', 'AZALEA', 'CANOLA', 'TULIP',
        'HYDRANGEA', 'LOTUS', 'SUNFLOWER',
        'BUCKWHEAT', 'COSMOS', 'PINK_MUHLY', 'SILVERGRASS', 'CHRYSANTHEMUM', 'MAPLE', 'GINKGO',
        'CAMELLIA', 'CHRISTMAS_TREE'
    )
);
COMMENT ON COLUMN plants.collection_flower IS '계절 도감·피드 꽃 필터 항목(CollectionFlower 19종). 미지정 시 NULL';
--rollback ALTER TABLE plants DROP COLUMN collection_flower;

-- 개화 카테고리가 지정된 식물은 같은 이름의 도감 항목으로 옮긴다(15종은 enum 이름이 같다).
-- 그 밖에는 도감 표시명과 이름이 같은 식물만 연결하고, 나머지는 관리자 식물 화면에서 지정한다.
--changeset peakda:20261202-001-seed-plants-collection-flower
UPDATE plants SET collection_flower = bloom_category WHERE bloom_category IS NOT NULL;
UPDATE plants p SET collection_flower = v.flower
FROM (VALUES
    ('매화', 'PLUM'), ('벚꽃', 'CHERRY'), ('개나리', 'FORSYTHIA'), ('진달래', 'AZALEA_KR'),
    ('철쭉', 'AZALEA'), ('유채꽃', 'CANOLA'), ('튤립', 'TULIP'),
    ('수국', 'HYDRANGEA'), ('연꽃', 'LOTUS'), ('해바라기', 'SUNFLOWER'),
    ('메밀꽃', 'BUCKWHEAT'), ('코스모스', 'COSMOS'), ('핑크뮬리', 'PINK_MUHLY'), ('억새', 'SILVERGRASS'),
    ('국화', 'CHRYSANTHEMUM'), ('단풍', 'MAPLE'), ('은행나무', 'GINKGO'),
    ('동백꽃', 'CAMELLIA'), ('트리 명소', 'CHRISTMAS_TREE'), ('트리', 'CHRISTMAS_TREE')
) AS v(name, flower)
WHERE p.name = v.name AND p.collection_flower IS NULL;
--rollback UPDATE plants SET collection_flower = NULL;
