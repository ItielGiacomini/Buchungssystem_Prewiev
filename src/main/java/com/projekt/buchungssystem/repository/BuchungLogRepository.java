package com.projekt.buchungssystem.repository;

import com.projekt.buchungssystem.model.BuchungLog;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface BuchungLogRepository extends JpaRepository<BuchungLog, Long> {
    List<BuchungLog> findByBuchungIdOrderByGeaendertAmDesc(Long buchungId);
    void deleteByBuchungId(Long buchungId);
}
