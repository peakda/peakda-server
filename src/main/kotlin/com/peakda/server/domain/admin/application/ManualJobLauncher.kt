package com.peakda.server.domain.admin.application

/**
 * 관리자 수동 실행 잡 계약. 구현은 스케줄러 인프라가 제공한다.
 *
 * 관리자 유스케이스는 등록 여부·실행 중 여부 확인과 감사 기록을 맡고, 이 계약은 잡 목록과 실행 시작만 맡는다.
 */
interface ManualJobLauncher {
    /** 수동 실행할 수 있는 잡 이름(오름차순). */
    fun jobNames(): List<String>

    /**
     * 등록된 잡을 비동기로 시작하고 바로 돌아온다. 크론의 `enabled` 설정과 무관하게 실행되며,
     * 실행 이력과 잡 단위 잠금은 각 잡 구현이 맡는다. 등록되지 않은 이름은 [IllegalArgumentException].
     */
    fun launch(jobName: String)
}
