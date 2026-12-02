package com.peakda.server.domain.collection.exception

import com.peakda.server.common.exception.BusinessException
import com.peakda.server.common.exception.ErrorCode

/** 도감 연도가 허용 범위(2000년~올해) 밖이다. */
class InvalidCollectionYearException : BusinessException(ErrorCode.INVALID_REQUEST)
