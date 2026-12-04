--liquibase formatted sql

-- 계절 도감 19종 중 해바라기만 연결할 식물이 없어 기록 태그로 수집할 수 없었다.
-- 같은 이름의 제안이 이미 있으면 새로 만들지 않고 연결만 채운다. 대기 중 제안은 승인하고, 거절된 제안은 상태를 바꾸지 않는다.
--changeset peakda:20261204-004-add-sunflower-plant
INSERT INTO plants (name, sort_order, status, approved_at, bloom_category, collection_flower, created_at, updated_at)
VALUES ('해바라기', 0, 'ACTIVE', now(), 'SUNFLOWER', 'SUNFLOWER', now(), now())
ON CONFLICT ON CONSTRAINT uk_plants_name DO UPDATE SET
    status            = CASE WHEN plants.status = 'PENDING' THEN 'ACTIVE' ELSE plants.status END,
    approved_at       = CASE WHEN plants.status = 'PENDING' THEN now() ELSE plants.approved_at END,
    bloom_category    = COALESCE(plants.bloom_category, 'SUNFLOWER'),
    collection_flower = COALESCE(plants.collection_flower, 'SUNFLOWER'),
    updated_at        = now();
INSERT INTO plant_seasons (plant_id, season)
SELECT id, 'SUMMER' FROM plants WHERE name = '해바라기'
ON CONFLICT ON CONSTRAINT pk_plant_seasons DO NOTHING;
--rollback DELETE FROM plant_seasons WHERE plant_id IN (SELECT id FROM plants WHERE name = '해바라기' AND suggested_by_user_id IS NULL);
--rollback DELETE FROM plants WHERE name = '해바라기' AND suggested_by_user_id IS NULL;
