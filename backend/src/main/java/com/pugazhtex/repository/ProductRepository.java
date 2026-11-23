package com.pugazhtex.repository;

import com.pugazhtex.model.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProductRepository extends JpaRepository<Product, String> {
    List<Product> findByCategory_Id(String categoryId);
    List<Product> findByInStockTrue();
    List<Product> findByIsFeaturedTrue();
    List<Product> findByIsTrendingTrue();
    long countByInStockTrue();
}
