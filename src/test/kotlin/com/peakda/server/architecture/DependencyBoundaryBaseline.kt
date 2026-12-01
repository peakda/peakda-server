package com.peakda.server.architecture

/**
 * 이번 경계 정리에서 다루지 않은 기존 의존의 파일별 목록. 경로는 `src/main/kotlin/com/peakda/server/` 기준이다.
 *
 * 여기 있는 항목은 허용 규칙이 아니라 남은 정리 대상이다. 새 항목을 추가하지 않고, 정리한 항목은 지운다.
 * 정리됐는데 남아 있는 항목은 [DependencyBoundaryTest] 가 실패로 알려 준다.
 */
internal object DependencyBoundaryBaseline {

    /** application 이 presentation 요청·응답 타입을 참조하는 기존 파일. */
    val applicationToPresentation: Map<String, Set<String>> = mapOf(
        "domain/admin/application/AdminSessionService.kt" to setOf(
            "com.peakda.server.domain.admin.presentation.response.AdminSessionResponse",
        ),
        "domain/auth/app/application/AppAuthService.kt" to setOf(
            "com.peakda.server.domain.auth.app.presentation.response.AppTokenResponse",
        ),
        "domain/auth/apple/application/AppleLoginService.kt" to setOf(
            "com.peakda.server.domain.auth.app.presentation.response.AppTokenResponse",
        ),
        "domain/auth/application/AuthService.kt" to setOf(
            "com.peakda.server.domain.auth.presentation.response.UserInfoResponse",
            "com.peakda.server.domain.auth.signup.presentation.request.SignupCompleteRequest",
            "com.peakda.server.domain.auth.signup.presentation.response.NicknameCheckResponse",
            "com.peakda.server.domain.user.presentation.response.ProfileImageResponse",
        ),
        "domain/auth/session/application/AuthSessionService.kt" to setOf(
            "com.peakda.server.domain.auth.session.presentation.response.DeviceSessionListResponse",
            "com.peakda.server.domain.auth.session.presentation.response.DeviceSessionResponse",
        ),
        "domain/congestion/application/CongestionLinkAdminService.kt" to setOf(
            "com.peakda.server.domain.congestion.presentation.response.CongestionLinkAdminResponse",
        ),
        "domain/curation/application/CurationAdminService.kt" to setOf(
            "com.peakda.server.domain.curation.presentation.response.CurationAdminDetailResponse",
            "com.peakda.server.domain.curation.presentation.response.CurationAdminDetailResponse.CurationAdminChapterResponse",
            "com.peakda.server.domain.curation.presentation.response.CurationAdminDetailResponse.CurationAdminRecommendationResponse",
            "com.peakda.server.domain.curation.presentation.response.CurationAdminSummaryResponse",
        ),
        "domain/curation/application/CurationCommandMapper.kt" to setOf(
            "com.peakda.server.domain.curation.presentation.request.UpsertCurationRequest",
        ),
        "domain/curation/application/CurationQueryService.kt" to setOf(
            "com.peakda.server.domain.curation.presentation.response.CurationCardResponse",
            "com.peakda.server.domain.curation.presentation.response.CurationDetailResponse",
            "com.peakda.server.domain.curation.presentation.response.CurationDetailResponse.CurationChapterResponse",
            "com.peakda.server.domain.curation.presentation.response.CurationDetailResponse.CurationRecommendationResponse",
            "com.peakda.server.domain.spot.presentation.response.SpotPreviewResponse.SpotPreviewItem",
        ),
        "domain/explore/application/ExploreService.kt" to setOf(
            "com.peakda.server.domain.explore.presentation.response.ExploreFestivalListResponse",
            "com.peakda.server.domain.explore.presentation.response.ExploreResponse",
            "com.peakda.server.domain.explore.presentation.response.ExploreResponse.ExploreFestivalItem",
            "com.peakda.server.domain.explore.presentation.response.ExploreResponse.ExploreSpotItem",
        ),
        "domain/festival/application/FestivalAdminCommandMapper.kt" to setOf(
            "com.peakda.server.domain.festival.presentation.request.SaveFestivalRequest",
        ),
        "domain/festival/application/FestivalAdminService.kt" to setOf(
            "com.peakda.server.domain.festival.presentation.response.FestivalAdminDetailResponse",
        ),
        "domain/festival/application/FestivalDetailService.kt" to setOf(
            "com.peakda.server.domain.festival.presentation.response.FestivalDetailResponse",
            "com.peakda.server.domain.festival.presentation.response.FestivalDetailResponse.FestivalEditorialResponse",
            "com.peakda.server.domain.festival.presentation.response.FestivalDetailResponse.FestivalHighlightResponse",
        ),
        "domain/festival/application/FestivalEditorialCommandMapper.kt" to setOf(
            "com.peakda.server.domain.festival.presentation.request.UpsertFestivalEditorialRequest",
        ),
        "domain/home/application/HomeSuggestionService.kt" to setOf(
            "com.peakda.server.domain.home.presentation.response.HomeSuggestionResponse",
        ),
        "domain/launchalert/application/LaunchAlertAdminService.kt" to setOf(
            "com.peakda.server.domain.launchalert.presentation.response.LaunchAlertDispatchResponse",
            "com.peakda.server.domain.launchalert.presentation.response.LaunchAlertSubscriptionResponse",
        ),
        "domain/launchalert/application/LaunchAlertMailTemplateService.kt" to setOf(
            "com.peakda.server.domain.launchalert.presentation.response.LaunchAlertMailTemplateResponse",
        ),
        "domain/notification/application/NoticeAdminService.kt" to setOf(
            "com.peakda.server.domain.notification.presentation.response.NoticeResponse",
        ),
        "domain/notification/application/NotificationService.kt" to setOf(
            "com.peakda.server.domain.notification.presentation.response.NotificationResponse",
        ),
        "domain/report/application/ReportAdminService.kt" to setOf(
            "com.peakda.server.domain.report.presentation.response.ReportReviewItemResponse",
            "com.peakda.server.domain.report.presentation.response.ReportTargetDetailResponse",
            "com.peakda.server.domain.report.presentation.response.ReportTargetSummaryResponse",
        ),
        "domain/search/application/SearchService.kt" to setOf(
            "com.peakda.server.domain.search.presentation.response.SpotSearchItem",
            "com.peakda.server.domain.search.presentation.response.TrendingSpotsResponse",
            "com.peakda.server.domain.search.presentation.response.TrendingSpotsResponse.TrendingSpotItem",
            "com.peakda.server.domain.search.presentation.response.UserSearchItem",
            "com.peakda.server.domain.spot.presentation.response.SpotPreviewResponse.BloomBadge",
        ),
        "domain/seasonal/application/BloomCalendarService.kt" to setOf(
            "com.peakda.server.domain.seasonal.presentation.response.BloomCalendarResponse",
            "com.peakda.server.domain.seasonal.presentation.response.BloomCalendarResponse.BloomCalendarDay",
        ),
        "domain/seasonal/application/BloomQueryService.kt" to setOf(
            "com.peakda.server.domain.seasonal.presentation.response.BloomPeakListResponse",
            "com.peakda.server.domain.seasonal.presentation.response.BloomPeakListResponse.BloomPeakItem",
        ),
        "domain/seasonal/application/SpotBloomMapService.kt" to setOf(
            "com.peakda.server.domain.seasonal.presentation.response.BloomMapResponse",
            "com.peakda.server.domain.seasonal.presentation.response.BloomMapResponse.BloomMapPin",
            "com.peakda.server.domain.seasonal.presentation.response.BloomMapResponse.BloomSlot",
            "com.peakda.server.domain.spot.presentation.response.PromotionalMapPinResponse",
        ),
        "domain/sitemap/application/SitemapService.kt" to setOf(
            "com.peakda.server.domain.sitemap.presentation.response.SitemapResponse",
            "com.peakda.server.domain.sitemap.presentation.response.SitemapResponse.SitemapEntry",
        ),
        "domain/spot/application/NorthPortPinService.kt" to setOf(
            "com.peakda.server.domain.spot.presentation.response.PromotionalMapPinResponse",
        ),
        "domain/spot/application/PlantService.kt" to setOf(
            "com.peakda.server.domain.spot.presentation.response.PlantResponse",
        ),
        "domain/spot/application/SpotDetailService.kt" to setOf(
            "com.peakda.server.domain.spot.presentation.response.SpotDetailResponse",
            "com.peakda.server.domain.spot.presentation.response.SpotDetailResponse.BloomBanner",
            "com.peakda.server.domain.spot.presentation.response.SpotDetailResponse.FavoriteState",
            "com.peakda.server.domain.spot.presentation.response.SpotDetailResponse.OperatingInfo",
            "com.peakda.server.domain.spot.presentation.response.SpotRecordSummaryResponse",
            "com.peakda.server.domain.visittiming.presentation.response.VisitTimingResponse",
        ),
        "domain/spot/application/SpotFavoriteListAssembler.kt" to setOf(
            "com.peakda.server.domain.spot.presentation.response.SpotFavoriteListResponse",
            "com.peakda.server.domain.spot.presentation.response.SpotFavoriteListResponse.BloomBanner",
            "com.peakda.server.domain.spot.presentation.response.SpotFavoriteResponse",
            "com.peakda.server.domain.spot.presentation.response.SpotFavoriteResponse.Bloom",
            "com.peakda.server.domain.spot.presentation.response.SpotFavoriteResponse.CategoryChip",
        ),
        "domain/spot/application/SpotFavoriteService.kt" to setOf(
            "com.peakda.server.domain.spot.presentation.response.SpotFavoriteListResponse",
            "com.peakda.server.domain.spot.presentation.response.SpotFavoriteResponse",
        ),
        "domain/spot/application/SpotPreviewService.kt" to setOf(
            "com.peakda.server.domain.spot.presentation.response.SpotPreviewResponse",
            "com.peakda.server.domain.spot.presentation.response.SpotPreviewResponse.BloomBadge",
            "com.peakda.server.domain.spot.presentation.response.SpotPreviewResponse.SpotPreviewItem",
        ),
        "domain/spot/application/SpotRecordResponseAssembler.kt" to setOf(
            "com.peakda.server.domain.spot.presentation.response.SpotRecordResponse",
            "com.peakda.server.domain.spot.presentation.response.SpotRecordSummaryResponse",
            "com.peakda.server.domain.spot.presentation.response.toRecordResponse",
            "com.peakda.server.domain.spot.presentation.response.toRecordSummaryResponse",
        ),
        "domain/spot/application/SpotRecordService.kt" to setOf(
            "com.peakda.server.domain.spot.presentation.response.SpotRecordResponse",
            "com.peakda.server.domain.spot.presentation.response.SpotRecordSummaryResponse",
        ),
        "domain/user/application/BlockService.kt" to setOf(
            "com.peakda.server.domain.user.presentation.response.BlockedUserResponse",
        ),
        "domain/user/application/FollowService.kt" to setOf(
            "com.peakda.server.domain.user.presentation.response.FollowSummaryResponse",
            "com.peakda.server.domain.user.presentation.response.FollowUserResponse",
        ),
        "domain/user/application/MyPageService.kt" to setOf(
            "com.peakda.server.domain.user.presentation.response.FavoriteCategoryResponse",
            "com.peakda.server.domain.user.presentation.response.MyPageResponse",
        ),
        "domain/user/application/UserProfileService.kt" to setOf(
            "com.peakda.server.domain.user.presentation.response.FavoriteCategoryResponse",
            "com.peakda.server.domain.user.presentation.response.UserProfileResponse",
        ),
        "domain/user/application/UserService.kt" to setOf(
            "com.peakda.server.domain.user.presentation.response.ProfileImageResponse",
        ),
        "domain/visittiming/application/VisitTimingService.kt" to setOf(
            "com.peakda.server.domain.visittiming.presentation.response.VisitTimingResponse",
        ),
    )

    /**
     * application 이 스케줄러 인프라를 참조하는 기존 파일.
     * 잡 실행 이력(history)은 관리자 화면이 조회하는 스케줄러 소유 테이블이고, 패키지 이동은 별도 결정으로 남긴다.
     * 수동 잡 등록·실행 구현(registry/executor/잡 타입·어댑터)은 이 목록에 들어갈 수 없고, 관리자 application 의 항목은 실행 이력 타입뿐이다.
     */
    val applicationToScheduler: Map<String, Set<String>> = mapOf(
        "domain/admin/application/SchedulerJobAdminService.kt" to setOf(
            "com.peakda.server.infrastructure.scheduler.history.SchedulerJobRunRepository",
            "com.peakda.server.infrastructure.scheduler.history.SchedulerJobStatus",
        ),
        "domain/admin/application/SchedulerJobRunView.kt" to setOf(
            "com.peakda.server.infrastructure.scheduler.history.SchedulerJobRun",
            "com.peakda.server.infrastructure.scheduler.history.SchedulerJobStatus",
        ),
        "domain/launchalert/application/LaunchAlertAdminService.kt" to setOf(
            "com.peakda.server.infrastructure.scheduler.SchedulerProperties",
        ),
    )
}
