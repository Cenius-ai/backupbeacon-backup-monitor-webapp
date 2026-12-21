package com.backupbeacon.repository;

import io.micronaut.data.annotation.Repository;
import com.backupbeacon.model.BackupRun;
import io.micronaut.data.jpa.repository.JpaRepository;

import java.util.List;

@Repository
public interface BackupRunRepository extends JpaRepository<BackupRun, Long> {

    List<BackupRun> findByJobIdOrderByStartedAtDesc(Long jobId);

    long countByJobId(Long jobId);

    void deleteByJobId(Long jobId);
}
