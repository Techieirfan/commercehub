package com.commercehub.location;
import org.springframework.data.jpa.repository.JpaRepository;
interface PickupRepository extends JpaRepository<PickupPoint,Long>{}
