package com.projekt.buchungssystem.repository;

import com.projekt.buchungssystem.model.Verfuegbarkeit;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface VerfuegbarkeitRepository extends JpaRepository<Verfuegbarkeit, Integer> {
    List<Verfuegbarkeit> findByMitarbeiterId(Integer mitarbeiterId);
    List<Verfuegbarkeit> findByMitarbeiterIdAndWochentag(Integer mitarbeiterId, Integer wochentag);
}
