--liquibase formatted sql

--changeset peakda:20261210-008-update-card-news-partner-links-comment
COMMENT ON TABLE card_news_partner_links IS '카드뉴스 제휴 링크(글마다 최대 2개). /api/card-news/partner-links/{id}/go 로 이동한다';
--rollback COMMENT ON TABLE card_news_partner_links IS '카드뉴스 제휴 링크(글마다 최대 2개). /go/{id} 로 이동한다';
