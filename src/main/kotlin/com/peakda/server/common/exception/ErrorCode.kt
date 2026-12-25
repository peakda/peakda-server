package com.peakda.server.common.exception

import org.springframework.http.HttpStatus

enum class ErrorCode(
    val httpStatus: HttpStatus,
    val message: String,
) {
    INTERNAL_SERVER_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "서버 내부 오류가 발생했습니다."),
    INVALID_REQUEST(HttpStatus.BAD_REQUEST, "요청 형식이 올바르지 않습니다."),
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "인증이 필요합니다."),
    FORBIDDEN(HttpStatus.FORBIDDEN, "접근 권한이 없습니다."),
    RESOURCE_NOT_FOUND(HttpStatus.NOT_FOUND, "요청한 리소스를 찾을 수 없습니다."),
    METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED, "지원하지 않는 HTTP 메서드입니다."),
    UNSUPPORTED_MEDIA_TYPE(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "지원하지 않는 요청 형식입니다."),

    REFRESH_TOKEN_EXPIRED(HttpStatus.UNAUTHORIZED, "리프레시 토큰이 만료되었습니다."),
    REFRESH_TOKEN_INVALID(HttpStatus.UNAUTHORIZED, "리프레시 토큰이 유효하지 않습니다."),
    AUTH_CODE_INVALID(HttpStatus.UNAUTHORIZED, "인증 코드가 유효하지 않거나 만료되었습니다."),
    SIGNUP_SESSION_EXPIRED(HttpStatus.UNAUTHORIZED, "회원가입 세션이 만료되었습니다."),
    DEVICE_SESSION_NOT_FOUND(HttpStatus.NOT_FOUND, "로그인된 기기를 찾을 수 없습니다."),

    OAUTH2_PROVIDER_NOT_SUPPORTED(HttpStatus.BAD_REQUEST, "지원하지 않는 소셜 로그인입니다."),
    APPLE_IDENTITY_TOKEN_INVALID(HttpStatus.UNAUTHORIZED, "애플 로그인 정보가 유효하지 않습니다. 다시 시도해 주세요."),

    NICKNAME_DUPLICATED(HttpStatus.CONFLICT, "이미 사용 중인 닉네임입니다."),
    NICKNAME_INVALID(HttpStatus.BAD_REQUEST, "닉네임은 특수문자를 제외하고 2~10자로 입력해 주세요."),
    PROFILE_ALREADY_COMPLETED(HttpStatus.CONFLICT, "이미 가입이 완료된 사용자입니다."),

    SELF_FOLLOW_NOT_ALLOWED(HttpStatus.BAD_REQUEST, "자기 자신은 팔로우할 수 없습니다."),
    SELF_BLOCK_NOT_ALLOWED(HttpStatus.BAD_REQUEST, "자기 자신은 차단할 수 없습니다."),
    SELF_REPORT_NOT_ALLOWED(HttpStatus.BAD_REQUEST, "본인 게시글은 신고할 수 없습니다."),

    EXTERNAL_API_UNAVAILABLE(HttpStatus.BAD_GATEWAY, "외부 API를 사용할 수 없습니다."),
    EXTERNAL_API_TIMEOUT(HttpStatus.GATEWAY_TIMEOUT, "외부 API 응답 시간이 초과되었습니다."),
    EXTERNAL_API_QUOTA_EXCEEDED(HttpStatus.TOO_MANY_REQUESTS, "외부 API 호출 한도를 초과했습니다."),
    EXTERNAL_API_AUTH_FAILED(HttpStatus.BAD_GATEWAY, "외부 API 인증에 실패했습니다."),
    EXTERNAL_API_INVALID_RESPONSE(HttpStatus.BAD_GATEWAY, "외부 API 응답 형식이 올바르지 않습니다."),
    EXTERNAL_API_BAD_REQUEST(HttpStatus.INTERNAL_SERVER_ERROR, "외부 API 요청 구성이 올바르지 않습니다."),

    IMAGE_REQUIRED(HttpStatus.BAD_REQUEST, "이미지 파일이 필요합니다."),
    INVALID_IMAGE_FORMAT(HttpStatus.BAD_REQUEST, "지원하지 않는 이미지 형식입니다."),
    IMAGE_SIZE_EXCEEDED(HttpStatus.PAYLOAD_TOO_LARGE, "이미지 크기가 허용 한도를 초과했습니다."),
    IMAGE_PROCESSING_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "이미지 처리에 실패했습니다."),
    STORAGE_UPLOAD_FAILED(HttpStatus.BAD_GATEWAY, "스토리지 업로드에 실패했습니다."),
    STORAGE_DELETE_FAILED(HttpStatus.BAD_GATEWAY, "스토리지 삭제에 실패했습니다."),
    STORAGE_DOWNLOAD_FAILED(HttpStatus.BAD_GATEWAY, "스토리지 조회에 실패했습니다."),

    SPOT_RECORD_PHOTO_LIMIT(HttpStatus.BAD_REQUEST, "스팟 기록 사진은 1장 이상 5장 이하로 첨부할 수 있습니다."),

    SPOT_NOT_FOUND(HttpStatus.NOT_FOUND, "스팟을 찾을 수 없습니다."),
    ATTRACTION_NOT_FOUND(HttpStatus.NOT_FOUND, "명소를 찾을 수 없습니다."),

    SPOT_FAVORITE_NOT_FOUND(HttpStatus.NOT_FOUND, "찜한 스팟을 찾을 수 없습니다."),

    SPOT_RECORD_NOT_FOUND(HttpStatus.NOT_FOUND, "스팟 기록을 찾을 수 없습니다."),
    SPOT_RECORD_FORBIDDEN(HttpStatus.FORBIDDEN, "본인이 작성한 스팟 기록만 수정/삭제할 수 있습니다."),
    SPOT_RECORD_INVALID_STATUS(HttpStatus.BAD_REQUEST, "게시에 필요한 필수 항목이 누락되었습니다."),
    SPOT_RECORD_INVALID_CONTENT_LINK(HttpStatus.BAD_REQUEST, "관련 콘텐츠 링크 주소가 올바르지 않습니다."),
    SPOT_RECORD_INVALID_AFFILIATE_LINK(HttpStatus.BAD_REQUEST, "제휴 상품 링크 주소나 상품명이 올바르지 않습니다."),

    PLANT_NOT_FOUND(HttpStatus.NOT_FOUND, "식물을 찾을 수 없습니다."),
    PLANT_INACTIVE(HttpStatus.BAD_REQUEST, "선택한 식물 중 사용할 수 없는 항목이 있습니다."),
    PLANT_SUGGESTION_DUPLICATE(HttpStatus.CONFLICT, "이미 등록되었거나 검토 중인 식물 이름입니다."),
    PLANT_SUGGESTION_RATE_LIMIT(HttpStatus.TOO_MANY_REQUESTS, "최근 24시간 식물 제안 한도를 초과했습니다."),

    NOTIFICATION_NOT_FOUND(HttpStatus.NOT_FOUND, "알림을 찾을 수 없습니다."),
    CURATION_NOT_FOUND(HttpStatus.NOT_FOUND, "큐레이션을 찾을 수 없습니다."),
    CARD_NEWS_NOT_FOUND(HttpStatus.NOT_FOUND, "카드뉴스를 찾을 수 없습니다."),
    CARD_NEWS_INVALID_PERIOD(HttpStatus.BAD_REQUEST, "노출 종료일은 시작일보다 빠를 수 없습니다."),
    CARD_NEWS_SPOT_REQUIRED(HttpStatus.BAD_REQUEST, "명소 추천은 연결 명소가 1개 이상 있어야 발행할 수 있습니다."),
    CARD_NEWS_SPOT_INVALID(HttpStatus.BAD_REQUEST, "연결 명소가 없거나 같은 명소가 두 번 들어 있습니다."),
    PARTNER_LINK_NOT_FOUND(HttpStatus.NOT_FOUND, "제휴 링크를 찾을 수 없습니다."),
    FESTIVAL_NOT_FOUND(HttpStatus.NOT_FOUND, "축제를 찾을 수 없습니다."),
    FESTIVAL_NOT_EDITABLE(HttpStatus.CONFLICT, "공공데이터에서 가져온 축제는 수정·삭제할 수 없습니다."),
    FESTIVAL_DUPLICATED(HttpStatus.CONFLICT, "같은 이름·장소·시작일의 축제가 이미 있습니다."),
    FESTIVAL_INVALID_PERIOD(HttpStatus.BAD_REQUEST, "종료일은 시작일보다 빠를 수 없습니다."),
    FESTIVAL_INVALID_COORDINATES(HttpStatus.BAD_REQUEST, "위도와 경도는 함께 입력해야 합니다."),
    FESTIVAL_EDITORIAL_NOT_FOUND(HttpStatus.NOT_FOUND, "축제 상세 정보를 찾을 수 없습니다."),
    FESTIVAL_EDITORIAL_NOT_PUBLISHED(HttpStatus.BAD_REQUEST, "발행된 축제 상세 정보만 고정할 수 있습니다."),
    FESTIVAL_MANAGED_AS_LANDMARK(HttpStatus.CONFLICT, "트리·일출 명소는 명소 관리에서 수정합니다."),
    LANDMARK_NOT_FOUND(HttpStatus.NOT_FOUND, "트리·일출 명소를 찾을 수 없습니다."),
    LANDMARK_INVALID(HttpStatus.BAD_REQUEST, "명소 입력값이 올바르지 않습니다."),
    LANDMARK_NOT_PUBLISHABLE(HttpStatus.BAD_REQUEST, "공개에 필요한 항목이 비어 있습니다."),
    LANDMARK_SPOT_UNAVAILABLE(HttpStatus.CONFLICT, "공개 중이고 좌표가 있는 명소를 공개 스팟에만 연결할 수 있습니다."),
    LANDMARK_TOUR_API_NOT_FOUND(HttpStatus.NOT_FOUND, "수집된 TourAPI 정보가 없습니다."),
    CONGESTION_LINK_NOT_FOUND(HttpStatus.NOT_FOUND, "혼잡도 연결을 찾을 수 없습니다."),
    CONGESTION_LINK_ATTRACTION_REQUIRED(HttpStatus.BAD_REQUEST, "연결할 명소를 지정해야 합니다."),

    REPORT_NOT_FOUND(HttpStatus.NOT_FOUND, "신고 내역을 찾을 수 없습니다."),
    REPORT_ALREADY_REVIEWED(HttpStatus.CONFLICT, "이미 심사가 끝난 신고입니다."),
    REPORT_ACTION_NOT_SUPPORTED(HttpStatus.BAD_REQUEST, "해당 신고 대상에 적용할 수 없는 조치입니다."),

    NOTICE_NOT_FOUND(HttpStatus.NOT_FOUND, "공지를 찾을 수 없습니다."),
    NOTICE_NOT_EDITABLE(HttpStatus.CONFLICT, "발송이 시작된 공지는 수정할 수 없습니다."),
    NOTICE_ALREADY_DISPATCHED(HttpStatus.CONFLICT, "이미 발송된 공지입니다."),

    WINTER_EVENT_ENDED(HttpStatus.CONFLICT, "겨울 이벤트가 마감되었습니다."),
    WINTER_BINGO_NOT_STARTED(HttpStatus.CONFLICT, "겨울 빙고를 먼저 시작해야 합니다."),
    WINTER_INVITE_NOT_FOUND(HttpStatus.NOT_FOUND, "초대를 찾을 수 없습니다."),
    WINTER_INVITE_INVALID(HttpStatus.BAD_REQUEST, "초대할 수 없는 미션이거나 겨울 명소가 아닙니다."),
    WINTER_COUPON_BINGO_INCOMPLETE(HttpStatus.CONFLICT, "빙고 9칸을 모두 채워야 응모할 수 있습니다."),
    WINTER_COUPON_ENTRY_INVALID(HttpStatus.BAD_REQUEST, "응모 내용을 다시 확인해 주세요."),
    WINTER_COUPON_ENTRY_NOT_FOUND(HttpStatus.NOT_FOUND, "응모 내용을 찾을 수 없습니다."),
    WINTER_COUPON_NOT_EDITABLE(HttpStatus.CONFLICT, "지금은 응모 내용을 바꿀 수 없습니다."),
    WINTER_COUPON_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE, "지금은 쿠폰 응모를 받을 수 없습니다."),
    WINTER_COUPON_ENTRY_CHANGED(HttpStatus.CONFLICT, "응모자가 내용을 바꿨습니다. 새로 확인해 주세요."),
    WINTER_COUPON_DRAW_NOT_READY(HttpStatus.CONFLICT, "마감 뒤 모든 응모를 확인하고 당첨자를 정해야 합니다."),
    WINTER_COUPON_ALREADY_ANNOUNCED(HttpStatus.CONFLICT, "이미 당첨자를 발표했습니다."),
    WINTER_COUPON_NOT_WINNER(HttpStatus.CONFLICT, "발표한 당첨자가 아닙니다."),

    USER_NOT_FOUND(HttpStatus.NOT_FOUND, "사용자를 찾을 수 없습니다."),
    USER_STATUS_NOT_CHANGEABLE(HttpStatus.CONFLICT, "현재 상태에서는 변경할 수 없습니다."),
    ADMIN_SELF_ACTION_NOT_ALLOWED(HttpStatus.BAD_REQUEST, "관리자 본인 계정에는 적용할 수 없습니다."),

    SCHEDULER_JOB_NOT_FOUND(HttpStatus.NOT_FOUND, "스케줄러 잡을 찾을 수 없습니다."),
    SCHEDULER_JOB_ALREADY_RUNNING(HttpStatus.CONFLICT, "이미 실행 중인 스케줄러 잡입니다."),

    LAUNCH_ALERT_CONSENT_REQUIRED(HttpStatus.BAD_REQUEST, "개인정보 수집·이용에 동의해야 알림을 신청할 수 있습니다."),
    LAUNCH_ALERT_RATE_LIMIT(HttpStatus.TOO_MANY_REQUESTS, "신청이 너무 많습니다. 잠시 후 다시 시도해 주세요."),
    LAUNCH_ALERT_SUBSCRIPTION_NOT_FOUND(HttpStatus.NOT_FOUND, "출시 알림 신청을 찾을 수 없습니다."),
    LAUNCH_ALERT_MAIL_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE, "메일 발송 또는 발송 잡이 꺼져 있습니다."),
    LAUNCH_ALERT_MAIL_SEND_FAILED(HttpStatus.BAD_GATEWAY, "메일을 보내지 못했습니다."),
    LAUNCH_ALERT_DISPATCH_IN_PROGRESS(HttpStatus.CONFLICT, "이미 출시 안내를 보내는 중입니다."),
    LAUNCH_ALERT_NO_RECIPIENTS(HttpStatus.BAD_REQUEST, "보낼 출시 알림 신청이 없습니다."),
    LAUNCH_ALERT_DISPATCH_NOT_FOUND(HttpStatus.NOT_FOUND, "출시 안내 발송을 찾을 수 없습니다."),
    LAUNCH_ALERT_DISPATCH_NOT_CANCELABLE(HttpStatus.CONFLICT, "보내는 중인 발송만 멈출 수 있습니다."),
    LAUNCH_ALERT_MAIL_TEMPLATE_NOT_FOUND(HttpStatus.NOT_FOUND, "출시 안내 메일 문구를 찾을 수 없습니다."),
}
