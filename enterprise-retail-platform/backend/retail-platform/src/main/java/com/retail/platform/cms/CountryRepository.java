package com.retail.platform.cms;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository("cmsCountryRepository")
public interface CountryRepository extends JpaRepository<Country, String> {
    List<Country> findByIsGccTrueAndIsActiveTrueOrderByCodeAsc();
    List<Country> findByIsActiveTrueOrderByCodeAsc();
}
