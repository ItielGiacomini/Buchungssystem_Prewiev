package com.projekt.buchungssystem.repository;

import com.projekt.buchungssystem.model.Mitarbeiter;
import com.projekt.buchungssystem.model.Zeiterfassung;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ZeiterfassungRepository extends JpaRepository<Zeiterfassung, Long> {

    List<Zeiterfassung> findByMitarbeiterOrderByDatumDescStartUhrzeitDesc(Mitarbeiter mitarbeiter);

    Optional<Zeiterfassung> findByMitarbeiterAndEndUhrzeitIsNull(Mitarbeiter mitarbeiter);

    List<Zeiterfassung> findByMitarbeiterAndDatumBetweenOrderByDatumDescStartUhrzeitDesc(
            Mitarbeiter mitarbeiter, LocalDate von, LocalDate bis);
}
