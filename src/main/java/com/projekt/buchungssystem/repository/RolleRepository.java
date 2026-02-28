package com.projekt.buchungssystem.repository;

import com.projekt.buchungssystem.model.Rolle;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RolleRepository extends JpaRepository<Rolle, Integer> {
    Rolle findByName(String name);
}
