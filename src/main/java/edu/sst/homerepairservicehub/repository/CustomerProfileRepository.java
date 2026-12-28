package edu.sst.homerepairservicehub.repository;

import edu.sst.homerepairservicehub.entity.CustomerProfile;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CustomerProfileRepository extends JpaRepository<CustomerProfile, Long> {
    @Query("""
            select distinct e from CustomerProfile e join e.tags t
            where lower(t) = lower(:tag)
            """)
    List<CustomerProfile> findDistinctByTag(@Param("tag") String tag, Pageable pageable);
}
