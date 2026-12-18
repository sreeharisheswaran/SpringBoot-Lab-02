package edu.sst.homerepairservicehub.repository;

import edu.sst.homerepairservicehub.entity.RepairRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface RepairRequestRepository extends JpaRepository<RepairRequest, Long> {

    /** Complete-tag match, ignoring case; each listing is returned once. */
    @Query("""
            select distinct r
            from RepairRequest r
            join r.categoryTags t
            where lower(t) = lower(:tag)
            order by r.id
            """)
    List<RepairRequest> findDistinctByTag(@Param("tag") String tag);

    /** Listings owned by the profile with the given id (field: RepairRequest.owner). */
    List<RepairRequest> findByOwner_Id(Long ownerId);
}
