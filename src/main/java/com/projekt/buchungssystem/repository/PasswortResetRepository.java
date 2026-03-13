package com.projekt.buchungssystem.repository;

import com.projekt.buchungssystem.model.Benutzer;
import com.projekt.buchungssystem.model.PasswortReset;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PasswortResetRepository extends JpaRepository<PasswortReset, Long> {
    Optional<PasswortReset> findByToken(String token);
    void deleteByBenutzerEmail(String email);
    // Invalidiert alle noch nicht verwendeten Token eines Benutzers (vor neuem Request)
    void deleteByBenutzerAndVerwendetFalse(Benutzer benutzer);
}
