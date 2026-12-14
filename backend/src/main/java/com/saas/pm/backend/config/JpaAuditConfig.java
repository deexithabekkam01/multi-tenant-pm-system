package com.saas.pm.backend.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/** Enables JPA auditing (@CreatedDate / @LastModifiedDate) on all entities. */
@Configuration
@EnableJpaAuditing
public class JpaAuditConfig {
}
