package com.peakda.server.domain.cardnews.exception

import com.peakda.server.common.exception.BusinessException
import com.peakda.server.common.exception.ErrorCode

class CardNewsNotFoundException : BusinessException(ErrorCode.CARD_NEWS_NOT_FOUND)

class CardNewsInvalidPeriodException : BusinessException(ErrorCode.CARD_NEWS_INVALID_PERIOD)

class CardNewsSpotRequiredException : BusinessException(ErrorCode.CARD_NEWS_SPOT_REQUIRED)

class CardNewsSpotInvalidException : BusinessException(ErrorCode.CARD_NEWS_SPOT_INVALID)

class CardNewsInvalidException : BusinessException(ErrorCode.INVALID_REQUEST)

class PartnerLinkNotFoundException : BusinessException(ErrorCode.PARTNER_LINK_NOT_FOUND)
