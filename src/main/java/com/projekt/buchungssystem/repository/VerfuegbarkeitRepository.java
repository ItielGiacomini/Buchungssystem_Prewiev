package com.projekt.buchungssystem.repository;

import com.projekt.buchungssystem.model.Verfuegbarkeit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface VerfuegbarkeitRepository extends JpaRepository<Verfuegbarkeit, Integer> {
    List<Verfuegbarkeit> findByMitarbeiterId(Integer mitarbeiterId);
    List<Verfuegbarkeit> findByMitarbeiterIdAndWochentag(Integer mitarbeiterId, Integer wochentag);
    boolean existsByMitarbeiterIdAndWochentag(Integer mitarbeiterId, Integer wochentag);

    // Alle Verfügbarkeiten für mehrere Mitarbeiter in einer Query
    @Query("SELECT v FROM Verfuegbarkeit v WHERE v.mitarbeiter.id IN :mitarbeiterIds")
    List<Verfuegbarkeit> findByMitarbeiterIdIn(@Param("mitarbeiterIds") List<Integer> mitarbeiterIds);
}
