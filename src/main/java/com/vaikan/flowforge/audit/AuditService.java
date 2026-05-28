package com.vaikan.flowforge.audit;

import com.vaikan.flowforge.tenant.Tenant;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditService {

    private static final Logger log = LoggerFactory.getLogger(AuditService.class);

    private final AuditLogRepository auditLogRepository;

    public AuditService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(Tenant tenant, AuditEventType eventType, String resourceType, UUID resourceId, String message) {
        auditLogRepository.save(new AuditLog(tenant, eventType, resourceType, resourceId, message));
        log.info("audit_event={} tenant={} resource_type={} resource_id={} message={}",
            eventType, tenant.getExternalId(), resourceType, resourceId, message);
    }
}
