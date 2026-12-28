package edu.sst.homerepairservicehub.repository;

import edu.sst.homerepairservicehub.entity.RepairRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RepairRequestRepository extends JpaRepository<RepairRequest, Long> {
    @Query(value = """
            select distinct e from RepairRequest e join e.tags t
            where lower(t) = lower(:tag)
            """, countQuery = """
            select count(distinct e.id) from RepairRequest e join e.tags t
            where lower(t) = lower(:tag)
            """)
    Page<RepairRequest> findDistinctByTag(@Param("tag") String tag, Pageable pageable);

    Page<RepairRequest> findByOwner_Id(long ownerId, Pageable pageable);
}
