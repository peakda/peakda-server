package com.peakda.server.domain.winter.exception

import com.peakda.server.common.exception.BusinessException
import com.peakda.server.common.exception.ErrorCode

class WinterEventEndedException : BusinessException(ErrorCode.WINTER_EVENT_ENDED)
class WinterBingoNotStartedException : BusinessException(ErrorCode.WINTER_BINGO_NOT_STARTED)
class WinterInviteNotFoundException : BusinessException(ErrorCode.WINTER_INVITE_NOT_FOUND)
class WinterInviteInvalidException : BusinessException(ErrorCode.WINTER_INVITE_INVALID)
