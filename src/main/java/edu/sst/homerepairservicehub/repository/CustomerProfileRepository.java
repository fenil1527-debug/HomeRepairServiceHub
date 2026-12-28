package edu.sst.homerepairservicehub.repository;

import edu.sst.homerepairservicehub.entity.CustomerProfile;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CustomerProfileRepository extends JpaRepository<CustomerProfile, Long> {
    Optional<CustomerProfile> findByEmailIgnoreCase(String email);

    @Query(value = """
            select distinct e from CustomerProfile e join e.tags t
            where lower(t) = lower(:tag)
            """, countQuery = """
            select count(distinct e.id) from CustomerProfile e join e.tags t
            where lower(t) = lower(:tag)
            """)
    Page<CustomerProfile> findDistinctByTag(@Param("tag") String tag, Pageable pageable);
}
