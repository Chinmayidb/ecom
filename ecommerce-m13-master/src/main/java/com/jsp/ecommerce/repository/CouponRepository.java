package com.jsp.ecommerce.repository;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.jsp.ecommerce.entity.Coupon;
public interface CouponRepository extends JpaRepository<Coupon, Long> {
    Optional<Coupon> findByCodeIgnoreCase(String code);
    boolean existsByCodeIgnoreCase(String code);
}
