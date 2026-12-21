package com.backupbeacon.repository;

import io.micronaut.data.annotation.Repository;
import com.backupbeacon.model.BackupJob;
import io.micronaut.data.jpa.repository.JpaRepository;
import io.micronaut.data.model.Sort;

import java.util.List;
import java.util.Optional;

@Repository
public interface BackupJobRepository extends JpaRepository<BackupJob, Long> {

    default List<BackupJob> findAllAlphabetical() {
        return findAll(Sort.of(Sort.Order.asc("name")));
    }

    Optional<BackupJob> findBySlug(String slug);

    Optional<BackupJob> findByNameIgnoreCase(String name);
}
