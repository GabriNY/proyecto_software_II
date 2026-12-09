package me.zhulin.shopapi.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;

import me.zhulin.shopapi.entity.OrderMain;
import me.zhulin.shopapi.service.OrderService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.web.bind.annotation.*;

@RestController
@CrossOrigin
@Tag(name = "Pedidos", description = "Consulta, cancelación y finalización de pedidos.")
public class OrderController {

    private static final SimpleGrantedAuthority ROL_CLIENTE = new SimpleGrantedAuthority("ROLE_CUSTOMER");

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @Operation(summary = "Listar pedidos",
            description = "Requiere JWT. El cliente solo recibe sus pedidos; los demás usuarios autenticados reciben la lista general. Las páginas comienzan en 1.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Página de pedidos", useReturnTypeSchema = true),
            @ApiResponse(responseCode = "400", description = "Parámetro de consulta con formato no válido", content = @Content(schema = @Schema(description = "El formato depende del manejador de errores"))),
            @ApiResponse(responseCode = "401", description = "Autenticación requerida o rechazada", content = @Content(schema = @Schema(description = "El formato depende del manejador de errores")))
    })
    @GetMapping("/order")
    public Page<OrderMain> orderList(@Parameter(description = "Número de página, comenzando en 1.") @RequestParam(value = "page", defaultValue = "1") Integer page,
                                     @Parameter(description = "Cantidad de elementos por página; valor por defecto: 10.") @RequestParam(value = "size", defaultValue = "10") Integer size,
                                     Authentication authentication) {
        PageRequest request = PageRequest.of(page - 1, size);
        if (esCliente(authentication)) {
            return orderService.findByBuyerEmail(authentication.getName(), request);
        }
        return orderService.findAll(request);
    }

    @Operation(summary = "Cancelar pedido",
            description = "Requiere JWT. Un cliente solo puede cancelar sus propios pedidos.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Pedido cancelado", content = @Content(mediaType = "application/json", schema = @Schema(implementation = OrderMain.class))),
            @ApiResponse(responseCode = "400", description = "Identificador con formato no válido", content = @Content(schema = @Schema(description = "El formato depende del manejador de errores"))),
            @ApiResponse(responseCode = "401", description = "Autenticación requerida o cliente que no es propietario", content = @Content)
    })
    @PatchMapping("/order/cancel/{id}")
    public ResponseEntity<OrderMain> cancel(@Parameter(description = "Identificador del pedido.") @PathVariable("id") Long orderId, @Parameter(hidden = true) Authentication authentication) {
        OrderMain orderMain = orderService.findOne(orderId);
        if (esCliente(authentication) && !esDueno(authentication, orderMain)) {
            return noAutorizado();
        }
        return ResponseEntity.ok(orderService.cancel(orderId));
    }

    @Operation(summary = "Finalizar pedido",
            description = "Requiere rol EMPLOYEE o MANAGER. El controlador también rechaza el rol CUSTOMER.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Pedido finalizado", content = @Content(mediaType = "application/json", schema = @Schema(implementation = OrderMain.class))),
            @ApiResponse(responseCode = "400", description = "Identificador con formato no válido", content = @Content(schema = @Schema(description = "El formato depende del manejador de errores"))),
            @ApiResponse(responseCode = "401", description = "Autenticación requerida o rechazo explícito del controlador", content = @Content),
            @ApiResponse(responseCode = "403", description = "Rol insuficiente", content = @Content(schema = @Schema(description = "El formato depende del manejador de errores")))
    })
    @PatchMapping("/order/finish/{id}")
    public ResponseEntity<OrderMain> finish(@Parameter(description = "Identificador del pedido.") @PathVariable("id") Long orderId, @Parameter(hidden = true) Authentication authentication) {
        if (esCliente(authentication)) {
            return noAutorizado();
        }
        return ResponseEntity.ok(orderService.finish(orderId));
    }

    @Operation(summary = "Consultar pedido",
            description = "Requiere JWT. Un cliente solo puede consultar sus propios pedidos.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Pedido solicitado", content = @Content(mediaType = "application/json", schema = @Schema(implementation = OrderMain.class))),
            @ApiResponse(responseCode = "400", description = "Identificador con formato no válido", content = @Content(schema = @Schema(description = "El formato depende del manejador de errores"))),
            @ApiResponse(responseCode = "401", description = "Autenticación requerida o cliente que no es propietario", content = @Content)
    })
    @GetMapping("/order/{id}")
    public ResponseEntity<OrderMain> show(@Parameter(description = "Identificador del pedido.") @PathVariable("id") Long orderId, @Parameter(hidden = true) Authentication authentication) {
        OrderMain orderMain = orderService.findOne(orderId);
        if (esCliente(authentication) && !esDueno(authentication, orderMain)) {
            return noAutorizado();
        }
        return ResponseEntity.ok(orderMain);
    }

    private boolean esCliente(Authentication authentication) {
        return authentication.getAuthorities().contains(ROL_CLIENTE);
    }

    private boolean esDueno(Authentication authentication, OrderMain orderMain) {
        return authentication.getName().equals(orderMain.getBuyerEmail());
    }

    private ResponseEntity<OrderMain> noAutorizado() {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    }
}