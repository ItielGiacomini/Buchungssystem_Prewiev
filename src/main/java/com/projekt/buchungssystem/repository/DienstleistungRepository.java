package com.projekt.buchungssystem.repository;

import com.projekt.buchungssystem.model.Dienstleistung;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface DienstleistungRepository extends JpaRepository<Dienstleistung, Integer> {
    List<Dienstleistung> findByAktivTrue();
}
