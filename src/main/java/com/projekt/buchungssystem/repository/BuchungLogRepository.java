package com.projekt.buchungssystem.repository;

import com.projekt.buchungssystem.model.BuchungLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface BuchungLogRepository extends JpaRepository<BuchungLog, Long> {
    List<BuchungLog> findByBuchungIdOrderByGeaendertAmDesc(Long buchungId);
    void deleteByBuchungId(Long buchungId);

    @Modifying
    @Query("DELETE FROM BuchungLog b WHERE b.buchung.id IN :buchungIds")
    void deleteByBuchungIdIn(@Param("buchungIds") List<Long> buchungIds);
}
