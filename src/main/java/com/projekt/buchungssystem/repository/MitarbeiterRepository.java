package com.projekt.buchungssystem.repository;

import com.projekt.buchungssystem.model.Benutzer;
import com.projekt.buchungssystem.model.Mitarbeiter;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface MitarbeiterRepository extends JpaRepository<Mitarbeiter, Integer> {
    List<Mitarbeiter> findByAktivTrue();
    long countByAktivTrue();
    Optional<Mitarbeiter> findByBenutzerAccount(Benutzer benutzerAccount);

    @Query("SELECT DISTINCT m FROM Mitarbeiter m LEFT JOIN FETCH m.dienstleistungen WHERE m.aktiv = true")
    List<Mitarbeiter> findByAktivTrueMitDienstleistungen();

    // Mitarbeiterprofil per E-Mail in einer einzigen Query (kein N+1 in getMitarbeiterProfil)
    @Query("SELECT m FROM Mitarbeiter m JOIN FETCH m.benutzerAccount b WHERE b.email = :email")
    Optional<Mitarbeiter> findByBenutzerAccountEmail(@Param("email") String email);
}
