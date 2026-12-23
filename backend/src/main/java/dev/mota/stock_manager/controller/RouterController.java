package dev.mota.stock_manager.controller;


import dev.mota.stock_manager.dto.CreateRouterRequest;
import dev.mota.stock_manager.dto.LinkClientRequest;

import dev.mota.stock_manager.dto.response.RouterResponse;
import dev.mota.stock_manager.enums.Status;
import dev.mota.stock_manager.service.RouterService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.UUID;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/routers")
@RequiredArgsConstructor
public class RouterController {

    private final RouterService routerService;

    @PostMapping
    public ResponseEntity<RouterResponse> create(@RequestBody CreateRouterRequest request) {
        RouterResponse response = routerService.create(request);

        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(response.id())
                .toUri();

        return ResponseEntity.created(location).body(response);
    }

    @GetMapping
    public ResponseEntity<List<RouterResponse>> findAll() {
        return ResponseEntity.ok(routerService.findAll());
    }

    @PutMapping("/{id}/client")
    public ResponseEntity<Map<String, String>> linkClient(@PathVariable UUID id, @RequestBody LinkClientRequest request) {
        routerService.linkClient(id, request.clientCode());
        return ResponseEntity.ok(Map.of("message", "Cliente vinculado ao roteador."));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> delete(@PathVariable UUID id) {
        routerService.delete(id);
        return ResponseEntity.ok(Map.of("message", "Roteador excluído."));
    }

    @PostMapping("/{id}/archive")
    public ResponseEntity<Map<String, String>> archive(@PathVariable UUID id) {
        routerService.archive(id);
        return ResponseEntity.ok(Map.of("message", "Roteador arquivado. Histórico preservado."));
    }
}
