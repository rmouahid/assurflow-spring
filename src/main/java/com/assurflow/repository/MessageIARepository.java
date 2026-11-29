package com.assurflow.repository;

import com.assurflow.model.MessageIA;
import com.assurflow.model.RoleMessage;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MessageIARepository extends JpaRepository<MessageIA, Long> {

    List<MessageIA> findByClientIdOrderByDateCreationDescIdDesc(Long clientId, Pageable page);

    long countByClientIdAndRoleAndDateCreationGreaterThanEqual(Long clientId, RoleMessage role, LocalDateTime depuis);
}
