package com.anjaniy.zerodha_kite_setup.repository;

import com.anjaniy.zerodha_kite_setup.model.KiteSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface KiteSessionRepository extends JpaRepository<KiteSession, Long> {

    Optional<KiteSession> findTopByOrderByCreatedAtDesc();
}

