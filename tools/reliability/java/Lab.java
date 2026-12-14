import com.fitset.FitsetApplication;
import com.fitset.global.security.token.JwtProvider;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.springframework.boot.SpringApplication;

public final class Lab {
    public static void main(String[] args) throws Exception {
        if ("serve".equals(args[0])) {
            var app = SpringApplication.run(FitsetApplication.class);
            var jwt = app.getBean(JwtProvider.class);
            var data = new StringBuilder().append(app.getEnvironment().getRequiredProperty("local.server.port")).append("\n");
            for (int i = 2; i < args.length; i++) {
                data.append(jwt.createAccessToken(UUID.fromString(args[i]))).append("\n");
            }
            Files.writeString(Path.of(args[1]), data);
            return;
        }
        var config = Flyway.configure()
                .dataSource(System.getenv("SPRING_DATASOURCE_URL"), System.getenv("SPRING_DATASOURCE_USERNAME"),
                        System.getenv("SPRING_DATASOURCE_PASSWORD"))
                .locations("classpath:db/migration")
                .cleanDisabled(true)
                .baselineOnMigrate(false);
        var flyway = config.load();
        switch (args[0]) {
            case "baseline" -> flyway.baseline();
            case "migrate" -> flyway.migrate();
            case "validate" -> flyway.validate();
            default -> throw new IllegalArgumentException(args[0]);
        }
    }
}
