package edu.sst.homerepairservicehub.repository;

import edu.sst.homerepairservicehub.entity.CustomerProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CustomerProfileRepository extends JpaRepository<CustomerProfile, Long> {

    /** Used to check whether a contact email is already taken. */
    Optional<CustomerProfile> findByEmailIgnoreCase(String email);

    /** Complete-tag match, ignoring case; each profile is returned once. */
    @Query("""
            select distinct p
            from CustomerProfile p
            join p.areaTags t
            where lower(t) = lower(:tag)
            order by p.id
            """)
    List<CustomerProfile> findDistinctByTag(@Param("tag") String tag);
}
