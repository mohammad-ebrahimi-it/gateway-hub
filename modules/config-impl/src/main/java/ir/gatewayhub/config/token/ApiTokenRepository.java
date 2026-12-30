package ir.gatewayhub.config.token;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ApiTokenRepository extends JpaRepository<ApiToken, Long> {

    @Query ("select t from ApiToken t join fetch t.gateway where t.tokenHash = :tokenHash")
    Optional<ApiToken> findByTokenHash(@Param("tokenHash") String tokenHash);

    Optional<ApiToken> findByIdAndGatewayId(Long id, Long gatewayId);

    List<ApiToken> findAllByGatewayIdOrderByCreatedAtDesc(Long gatewayId);
}