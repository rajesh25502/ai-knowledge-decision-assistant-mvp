package com.example.kda.repo;
import com.example.kda.model.Organization; import org.springframework.data.jpa.repository.JpaRepository; import java.util.Optional;
public interface OrganizationRepository extends JpaRepository<Organization,Long>{
 Optional<Organization> findByEmail(String email);
 boolean existsByEmail(String email);
 Optional<Organization> findByAssistantToken(String token);
}
