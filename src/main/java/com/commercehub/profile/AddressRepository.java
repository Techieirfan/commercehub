package com.commercehub.profile;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
interface AddressRepository extends JpaRepository<Address,Long>{
    List<Address> findByAccountEmailOrderByIdAsc(String email);
    Optional<Address> findByIdAndAccountEmail(Long id,String email);
    @Query("select distinct a.city from Address a where a.account.email=:email order by a.city")
    List<String> cities(@Param("email")String email);
}
