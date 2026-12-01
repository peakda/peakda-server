package com.peakda.server.domain.admin.application

/**
 * 관리자 변경 작업의 감사 기록 계약.
 *
 * 구현은 호출한 서비스의 트랜잭션에 참여한다. 업무 변경이 롤백되면 감사 기록도 함께 롤백되고, 커밋되면 같은 커밋에 남는다.
 * 별도 트랜잭션이나 비동기 이벤트로 바꾸면 이 원자성이 깨지므로 그렇게 구현하지 않는다.
 * 호출한 쪽에 트랜잭션이 없으면(예: 수동 잡 실행) 저장 즉시 커밋된다.
 *
 * 다른 도메인은 이 계약과 [RecordAdminAuditCommand], 감사 enum 만 참조하고 저장 구현([JpaAdminAuditRecorder])이나
 * 감사 repository 를 직접 쓰지 않는다. 경계는 `DependencyBoundaryTest` 가 검사한다.
 */
interface AdminAuditRecorder {
    fun record(command: RecordAdminAuditCommand)
}
