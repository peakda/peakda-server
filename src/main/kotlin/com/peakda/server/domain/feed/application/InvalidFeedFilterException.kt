package com.peakda.server.domain.feed.application

import com.peakda.server.common.exception.BusinessException
import com.peakda.server.common.exception.ErrorCode

/** 꽃 필터를 전체가 아닌 탭(관심 식물·팔로잉)과 함께 요청했다. */
class InvalidFeedFilterException : BusinessException(ErrorCode.INVALID_REQUEST)
