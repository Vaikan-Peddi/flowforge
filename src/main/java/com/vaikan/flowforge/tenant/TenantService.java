package com.vaikan.flowforge.tenant;

import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class TenantService {

    public static final String DEFAULT_TENANT = "default";

    private final TenantRepository tenantRepository;

    public TenantService(TenantRepository tenantRepository) {
        this.tenantRepository = tenantRepository;
    }

    @Transactional
    public Tenant resolveTenant(String tenantHeader) {
        String externalId = normalize(tenantHeader);
        return tenantRepository.findByExternalId(externalId)
            .orElseGet(() -> tenantRepository.save(new Tenant(externalId, displayName(externalId))));
    }

    private String normalize(String tenantHeader) {
        if (!StringUtils.hasText(tenantHeader)) {
            return DEFAULT_TENANT;
        }
        return tenantHeader.trim().toLowerCase(Locale.ROOT);
    }

    private String displayName(String externalId) {
        if (DEFAULT_TENANT.equals(externalId)) {
            return "Default Tenant";
        }
        return externalId;
    }
}
