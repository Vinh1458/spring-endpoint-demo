package com.ideahome.audit;

import org.springframework.stereotype.Service;

@Service
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;

    public AuditLogService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    public void record(String action, String entityType, Long entityId, String actor) {
        auditLogRepository.save(new AuditLog(action, entityType, entityId, actor));
    }
}
