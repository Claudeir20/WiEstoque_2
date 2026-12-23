package dev.mota.stock_manager.service;

import dev.mota.stock_manager.dto.CreateMovementRequest;
import dev.mota.stock_manager.dto.MovementItemRequest;
import dev.mota.stock_manager.dto.response.MovementResponse;
import dev.mota.stock_manager.dto.response.RouterResponse;
import dev.mota.stock_manager.entity.*;
import dev.mota.stock_manager.enums.MovementType;
import dev.mota.stock_manager.mapper.MovementMapper;
import dev.mota.stock_manager.repository.MovementItemRepository;
import dev.mota.stock_manager.repository.MovementRepository;
import dev.mota.stock_manager.repository.ProductRepository;
import dev.mota.stock_manager.repository.RouterRepository;
import dev.mota.stock_manager.repository.TechnicianRepository;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.data.domain.Sort;

@Service
@RequiredArgsConstructor
public class MovementService {

    private final MovementRepository movementRepository;
    private final MovementMapper movementMapper;
    private final TechnicianRepository technicianRepository;
    private final ProductRepository productRepository;
    private final RouterRepository routerRepository;
    private final MovementItemRepository movementItemRepository;

    /** Quantos dias para trás uma movimentação pode ser lançada. */
    static final int MAX_DAYS_BACK = 30;



    @Transactional
    public MovementResponse createMovement(CreateMovementRequest request){

        if (request.type() == null || request.items() == null || request.items().isEmpty()) {
            throw new IllegalArgumentException("Informe o tipo e ao menos um item.");
        }
        if (request.observation() != null && request.observation().length() > 255) {
            throw new IllegalArgumentException("A observação deve ter até 255 caracteres.");
        }
        Technician technician = null;
        if (request.technicianId() != null) {
            technician = technicianRepository.findById(request.technicianId())
                .orElseThrow(() -> new IllegalArgumentException("Técnico não encontrado."));

            if (!technician.isActive()) throw new IllegalArgumentException("Técnico inativo.");
        } else if (request.type() != MovementType.ENTRY) {
            throw new IllegalArgumentException("Selecione um técnico.");
        }

        Movement movement = Movement.create(
                request.technicianId(),
                request.type(),
                request.observation()
        );
        if (request.date() != null && !request.date().equals(LocalDate.now())) {
            movement.occurredAt(pastDate(request));
        }

        request.items().forEach(item -> addItem(movement, item));

        movementRepository.save(movement);

        return movementMapper.toResponse(movement, technician == null ? "Entrada de estoque" : technician.getName());

    }

    /**
     * Data e hora de uma movimentação lançada depois do dia em que aconteceu.
     * Um roteador não pode ter a movimentação nova antes da última que já tem,
     * senão o histórico deixaria de bater com a situação atual dele.
     */
    private LocalDateTime pastDate(CreateMovementRequest request) {
        LocalDate day = request.date();
        LocalDate today = LocalDate.now();
        if (day.isAfter(today)) {
            throw new IllegalArgumentException("A data da movimentação não pode ser futura.");
        }
        if (day.isBefore(today.minusDays(MAX_DAYS_BACK))) {
            throw new IllegalArgumentException("A data da movimentação pode ser de até " + MAX_DAYS_BACK + " dias atrás.");
        }
        LocalDateTime when = day.atTime(LocalTime.now());
        for (MovementItemRequest item : request.items()) {
            if (item == null || item.routerId() == null) continue;
            var last = movementItemRepository.findFirstByRouterIdOrderByMovementDateDesc(item.routerId());
            if (last.isEmpty()) continue;
            LocalDateTime lastDate = last.get().getMovement().getDate();
            if (lastDate.toLocalDate().isAfter(day)) {
                throw new IllegalArgumentException("O roteador " + last.get().getRouter().getAssetNumber()
                    + " já tem movimentação em " + lastDate.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                    + ". Use essa data ou uma posterior.");
            }
            if (!when.isAfter(lastDate)) when = lastDate.plusSeconds(1);
        }
        return when;
    }

    private void  addItem(Movement movement, MovementItemRequest item){
        if (item == null || item.type() == null) throw new IllegalArgumentException("Tipo de item obrigatório.");
        switch (item.type()){
            case PRODUCT -> {
                if (item.productId() == null || item.routerId() != null) throw new IllegalArgumentException("Material inválido.");
                Product product = productRepository.findById(item.productId())
                        .orElseThrow(() -> new IllegalArgumentException("Material não encontrado."));
                movement.addProduct(product, item.quantity());
            }
            case ROUTER -> {
                if (item.routerId() == null || item.productId() != null || item.quantity() != 1) throw new IllegalArgumentException("Roteadores devem ter quantidade 1.");
                Router router = routerRepository.findById(item.routerId())
                        .orElseThrow(() -> new IllegalArgumentException("Roteador não encontrado."));
                movement.addRouter(router, item.clientCode());
            }
        }
    }
    @Transactional(readOnly = true)
    public List<MovementResponse> findAll() {
        Map<UUID, String> names = technicianRepository.findAll().stream()
            .collect(Collectors.toMap(Technician::getId, Technician::getName));
        return movementRepository.findAll(Sort.by("date").descending()).stream()
            .map(m -> movementMapper.toResponse(m, m.getTechnicianId() == null ? "Entrada de estoque" : names.getOrDefault(m.getTechnicianId(), "Técnico"))).toList();
    }
}
