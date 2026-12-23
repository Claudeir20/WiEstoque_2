package dev.mota.stock_manager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.beans.factory.annotation.Value;
import java.net.http.*;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
    "spring.datasource.url=jdbc:h2:mem:movementdate;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa", "spring.datasource.password=",
    "spring.jpa.show-sql=false", TestSession.ADMIN_EMAIL, TestSession.ADMIN_PASSWORD
})
class MovementDateIntegrationTest {
    @Value("${local.server.port}") int port;
    private TestSession session;
    private final LocalDate today = LocalDate.now();

    @BeforeEach
    void login() throws Exception {
        session = new TestSession(port);
    }

    private HttpResponse<String> request(String method, String path, String body) throws Exception {
        return session.request(method, path, body);
    }

    private String create(String path, String body) throws Exception {
        var response = request("POST", path, body);
        assertEquals(201, response.statusCode(), response.body());
        return response.body().split("\"id\":\"")[1].split("\"")[0];
    }

    private HttpResponse<String> move(String type, String technician, String router, LocalDate date) throws Exception {
        return request("POST", "/movements", "{\"type\":\"" + type + "\",\"technicianId\":\"" + technician
            + "\",\"date\":" + (date == null ? "null" : "\"" + date + "\"")
            + ",\"items\":[{\"type\":\"ROUTER\",\"routerId\":\"" + router + "\",\"quantity\":1}]}");
    }

    private String dateOf(HttpResponse<String> response) {
        assertEquals(201, response.statusCode(), response.body());
        return response.body().split("\"date\":\"")[1].substring(0, 10);
    }

    @Test
    void registersMovementsOnPastDatesWithinTheLimit() throws Exception {
        String tech = create("/technicians", "{\"name\":\"Equipe data\",\"sector\":\"Centro\"}");
        String router = create("/routers", "{\"assetNumber\":\"PAT-DATA\",\"model\":\"ZTE\",\"serialNumber\":\"SN-DATA\",\"mac\":\"001122334488\"}");

        assertEquals(400, move("WITHDRAWAL", tech, router, today.plusDays(1)).statusCode());
        assertEquals(400, move("WITHDRAWAL", tech, router, today.minusDays(31)).statusCode());

        assertEquals(today.minusDays(5).toString(), dateOf(move("WITHDRAWAL", tech, router, today.minusDays(5))));

        var beforeWithdrawal = move("RETURN", tech, router, today.minusDays(6));
        assertEquals(400, beforeWithdrawal.statusCode());
        assertTrue(beforeWithdrawal.body().contains("PAT-DATA"), beforeWithdrawal.body());

        assertEquals(today.minusDays(5).toString(), dateOf(move("RETURN", tech, router, today.minusDays(5))));
        String movements = request("GET", "/movements", null).body();
        assertTrue(movements.indexOf("\"type\":\"RETURN\"") < movements.indexOf("\"type\":\"WITHDRAWAL\""),
            "Na mesma data, a devolução fica depois da saída");

        assertEquals(today.toString(), dateOf(move("WITHDRAWAL", tech, router, null)));
    }
}
