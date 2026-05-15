package com.example.stock.repository;

import com.example.stock.entity.Strategy;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface StrategyRepository extends JpaRepository<Strategy, Long> {
    List<Strategy> findByType(String type);
    List<Strategy> findByNameContaining(String name);
}