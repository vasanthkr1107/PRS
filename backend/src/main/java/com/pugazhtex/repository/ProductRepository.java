package com.pugazhtex.repository;

import com.pugazhtex.model.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProductRepository extends JpaRepository<Product, String> {
    @EntityGraph(attributePaths = {"category"})
    Page<Product> findAll(Pageable pageable);

    @EntityGraph(attributePaths = {"category"})
    Page<Product> findByCategory_Id(String categoryId, Pageable pageable);

    @EntityGraph(attributePaths = {"category"})
    Page<Product> findByInStockTrue(Pageable pageable);

    @EntityGraph(attributePaths = {"category"})
    Page<Product> findByIsFeaturedTrue(Pageable pageable);

    @EntityGraph(attributePaths = {"category"})
    Page<Product> findByIsTrendingTrue(Pageable pageable);

    @EntityGraph(attributePaths = {"category", "gallery"})
    @Query("SELECT p FROM Product p WHERE p.id = :id")
    Optional<Product> findDetailById(@Param("id") String id);

    List<Product> findByCategory_Id(String categoryId);
    List<Product> findByInStockTrue();
    List<Product> findByIsFeaturedTrue();
    List<Product> findByIsTrendingTrue();
    long countByInStockTrue();

    @Modifying(flushAutomatically = true)
    @Query("UPDATE Product p SET p.stockQuantity = p.stockQuantity - :qty, " +
           "p.inStock = CASE WHEN (p.stockQuantity - :qty) > 0 THEN true ELSE false END " +
           "WHERE p.id = :id AND p.inStock = true AND p.stockQuantity >= :qty")
    int decrementStock(@Param("id") String id, @Param("qty") int qty);

    @Modifying(flushAutomatically = true)
    @Query("UPDATE Product p SET p.stockQuantity = p.stockQuantity + :qty, " +
           "p.inStock = CASE WHEN (p.stockQuantity + :qty) > 0 THEN true ELSE false END " +
           "WHERE p.id = :id")
    int incrementStock(@Param("id") String id, @Param("qty") int qty);
}
