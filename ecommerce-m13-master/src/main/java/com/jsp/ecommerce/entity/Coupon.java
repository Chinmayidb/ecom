package com.jsp.ecommerce.entity;
import java.time.LocalDate;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
@Entity
@Getter
@Setter
public class Coupon {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true)
    private String code;
    @Column(nullable = false)
    private Double discountPercent;
    @Column(nullable = false)
    private Double minOrderAmount;
    @Column(nullable = false)
    private Integer usageLimit;
    @Column(nullable = false)
    private Integer usedCount = 0;
    @Column(nullable = false)
    private LocalDate expiryDate;
    @Column(nullable = false)
    private Boolean active = true;
}
