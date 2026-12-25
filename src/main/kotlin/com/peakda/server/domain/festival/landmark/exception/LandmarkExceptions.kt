package com.peakda.server.domain.festival.landmark.exception

import com.peakda.server.common.exception.BusinessException
import com.peakda.server.common.exception.ErrorCode

class LandmarkNotFoundException : BusinessException(ErrorCode.LANDMARK_NOT_FOUND)

class LandmarkInvalidException : BusinessException(ErrorCode.LANDMARK_INVALID)

class LandmarkNotPublishableException : BusinessException(ErrorCode.LANDMARK_NOT_PUBLISHABLE)

class LandmarkTourApiNotFoundException : BusinessException(ErrorCode.LANDMARK_TOUR_API_NOT_FOUND)

class LandmarkTimingDateInvalidException : BusinessException(ErrorCode.INVALID_REQUEST)

class LandmarkSpotUnavailableException : BusinessException(ErrorCode.LANDMARK_SPOT_UNAVAILABLE)
