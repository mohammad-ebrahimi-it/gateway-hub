package ir.gatewayhub.monolith;

import org.flywaydb.core.Flyway;
import org.springframework.boot.flyway.autoconfigure.FlywayMigrationStrategy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;

@Configuration
public class FlywayModulesConfiguration {

    @Bean
    FlywayMigrationStrategy moduleMigrations(DataSource dataSource) {
        return ignored -> {
            migrate(dataSource, "config");
            migrate(dataSource, "payment");
        };
    }

    private void migrate(DataSource dataSource, String module) {
        Flyway.configure()
                .dataSource(dataSource)
                .locations("classpath:db/migration/" + module)
                .table("flyway_history_" + module)
                .baselineOnMigrate(true)
                .baselineVersion("0")
                .load()
                .migrate();
    }
}
