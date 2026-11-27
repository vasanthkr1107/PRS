package com.pugazhtex.repository;

import com.pugazhtex.model.ProductImage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface ProductImageRepository extends JpaRepository<ProductImage, Long> {
    List<ProductImage> findByProduct_IdOrderByDisplayOrderAsc(String productId);
    List<ProductImage> findByProduct_IdOrderByIsPrimaryDescDisplayOrderAsc(String productId);
    List<ProductImage> findByProduct_IdInOrderByIsPrimaryDescDisplayOrderAsc(Collection<String> productIds);
    Optional<ProductImage> findByIdAndProduct_Id(Long id, String productId);
    long countByProduct_Id(String productId);
    long countByImageUrl(String imageUrl);
    void deleteByProduct_Id(String productId);
}
