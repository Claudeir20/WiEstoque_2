package dev.mota.stock_manager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.beans.factory.annotation.Value;
import java.net.http.*;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
    "spring.datasource.url=jdbc:h2:mem:clientlink;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa", "spring.datasource.password=",
    "spring.jpa.show-sql=false", TestSession.ADMIN_EMAIL, TestSession.ADMIN_PASSWORD
})
class RouterClientLinkIntegrationTest {
    @Value("${local.server.port}") int port;
    private TestSession session;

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

    private HttpResponse<String> move(String type, String technician, String router) throws Exception {
        return request("POST", "/movements", "{\"type\":\"" + type + "\",\"technicianId\":\"" + technician
            + "\",\"items\":[{\"type\":\"ROUTER\",\"routerId\":\"" + router + "\",\"quantity\":1}]}");
    }

    private HttpResponse<String> link(String router, String code) throws Exception {
        return request("PUT", "/routers/" + router + "/client", "{\"clientCode\":\"" + code + "\"}");
    }

    @Test
    void linksClientToTheLatestWithdrawalOfAnOutOfStockRouter() throws Exception {
        String tech = create("/technicians", "{\"name\":\"Equipe cliente\",\"sector\":\"Centro\"}");
        String router = create("/routers", "{\"assetNumber\":\"PAT-CLI\",\"model\":\"ZTE\",\"serialNumber\":\"SN-CLI\",\"mac\":\"001122334477\"}");

        assertEquals(400, link(router, "123").statusCode(), "Roteador em estoque não tem cliente");

        assertEquals(201, move("WITHDRAWAL", tech, router).statusCode());
        assertEquals(200, link(router, "  CLI-4521  ").statusCode());
        assertTrue(request("GET", "/movements", null).body().contains("\"clientCode\":\"CLI-4521\""));

        assertEquals(400, link(router, "x".repeat(256)).statusCode());
        assertEquals(200, link(router, "").statusCode(), "Código vazio remove o vínculo");
        assertFalse(request("GET", "/movements", null).body().contains("CLI-4521"));

        assertEquals(201, move("RETURN", tech, router).statusCode());
        assertEquals(400, link(router, "999").statusCode());
        assertEquals(404, link("00000000-0000-0000-0000-000000000000", "1").statusCode());
    }
}
