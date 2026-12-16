package com.retail.platform.cms;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SupportedLocaleRepository extends JpaRepository<SupportedLocale, String> {
    List<SupportedLocale> findByIsActiveTrue();
}
