package edu.sst.independentmakersmarketplace.repository;

import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface SellerProfileRepository extends JpaRepository<SellerProfile, Long> {

	@Query("select profile from SellerProfile profile where lower(profile.contactEmail) = lower(:email)")
	Optional<SellerProfile> findByEmailIgnoreCase(@Param("email") String email);

	@Query(value = "select distinct profile from SellerProfile profile join profile.makerCategories tag "
			+ "where lower(tag) = lower(:tag)",
			countQuery = "select count(distinct profile.id) from SellerProfile profile "
					+ "join profile.makerCategories tag where lower(tag) = lower(:tag)")
	Page<SellerProfile> findDistinctByTag(@Param("tag") String tag, Pageable pageable);
}
