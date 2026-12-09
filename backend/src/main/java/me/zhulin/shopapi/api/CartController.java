package me.zhulin.shopapi.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;


import me.zhulin.shopapi.entity.Cart;
import me.zhulin.shopapi.entity.ProductInOrder;
import me.zhulin.shopapi.entity.User;
import me.zhulin.shopapi.exception.MyException;
import me.zhulin.shopapi.form.ItemForm;
import me.zhulin.shopapi.service.CartService;
import me.zhulin.shopapi.service.ProductInOrderService;
import me.zhulin.shopapi.service.ProductService;
import me.zhulin.shopapi.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.security.Principal;
import java.util.Collection;
import java.util.Collections;

/**
 * Created By Zhu Lin on 3/11/2018.
 */
@CrossOrigin
@RestController
@RequestMapping("/cart")
@Tag(name = "Carrito", description = "Gestión del carrito del cliente autenticado.")
public class CartController {
    
    private final CartService cartService;

    private final UserService userService;

    private final ProductService productService;

    private final ProductInOrderService productInOrderService;

    public CartController(
            CartService cartService,
            UserService userService,
            ProductService productService,
            ProductInOrderService productInOrderService) {

        this.cartService = cartService;
        this.userService = userService;
        this.productService = productService;
        this.productInOrderService = productInOrderService;
    }


    
    @Operation(summary = "Combinar carrito",
            description = "Requiere rol CUSTOMER. Combina los productos del carrito local con el del usuario autenticado.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Carrito resultante", content = @Content(mediaType = "application/json", schema = @Schema(implementation = Cart.class))),
            @ApiResponse(responseCode = "400", description = "La combinación del carrito produjo MyException", content = @Content),
            @ApiResponse(responseCode = "401", description = "Autenticación requerida o rechazada", content = @Content(schema = @Schema(description = "El formato depende del manejador de errores"))),
            @ApiResponse(responseCode = "403", description = "Rol insuficiente", content = @Content(schema = @Schema(description = "El formato depende del manejador de errores")))
    })
    @PostMapping("")
    public ResponseEntity<Cart> mergeCart(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Arreglo de productos del carrito local.", required = true) @RequestBody Collection<ProductInOrder> productInOrders,
            @Parameter(hidden = true) Principal principal) {

        User user = userService.findOne(principal.getName());

        try {
            cartService.mergeLocalCart(productInOrders, user);

            return ResponseEntity.ok(cartService.getCart(user));

        } catch (MyException e) {

            return ResponseEntity.badRequest().build();
        }
    }


    @Operation(summary = "Consultar carrito",
            description = "Requiere rol CUSTOMER. Devuelve el carrito del usuario autenticado.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Carrito del cliente", content = @Content(mediaType = "application/json", schema = @Schema(implementation = Cart.class))),
            @ApiResponse(responseCode = "401", description = "Autenticación requerida o rechazada", content = @Content(schema = @Schema(description = "El formato depende del manejador de errores"))),
            @ApiResponse(responseCode = "403", description = "Rol insuficiente", content = @Content(schema = @Schema(description = "El formato depende del manejador de errores")))
    })
    @GetMapping("")
    public Cart getCart(@Parameter(hidden = true) Principal principal) {
        User user = userService.findOne(principal.getName());
        return cartService.getCart(user);
    }


    
    @Operation(summary = "Añadir producto al carrito",
            description = "Requiere rol CUSTOMER. Devuelve true si se combina correctamente el producto y false si se devuelve un error de combinación o se captura MyException.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Resultado booleano de la operación: true o false", content = @Content(mediaType = "application/json", schema = @Schema(type = "boolean"))),
            @ApiResponse(responseCode = "401", description = "Autenticación requerida o rechazada", content = @Content(schema = @Schema(description = "El formato depende del manejador de errores"))),
            @ApiResponse(responseCode = "403", description = "Rol insuficiente", content = @Content(schema = @Schema(description = "El formato depende del manejador de errores")))
    })
    @PostMapping("/add")
    public boolean addToCart(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Identificador del producto y cantidad solicitada.", required = true) @RequestBody ItemForm form,
            @Parameter(hidden = true) Principal principal) {

        try {
            var productInfo =
                    productService.findOne(form.getProductId());

            ProductInOrder producto =
                    new ProductInOrder(
                            productInfo,
                            form.getQuantity()
                    );

            ResponseEntity<Cart> respuesta =
                    mergeCart(
                            Collections.singleton(producto),
                            principal
                    );

            return respuesta.getStatusCode().is2xxSuccessful();

        } catch (MyException e) {
            return false;
        }
    }


    @Operation(summary = "Modificar cantidad",
            description = "Requiere rol CUSTOMER. Recibe la nueva cantidad como un entero JSON, no como un objeto.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Producto del carrito actualizado", content = @Content(mediaType = "application/json", schema = @Schema(implementation = ProductInOrder.class))),
            @ApiResponse(responseCode = "400", description = "Cuerpo de solicitud con formato no válido", content = @Content(schema = @Schema(description = "El formato depende del manejador de errores"))),
            @ApiResponse(responseCode = "401", description = "Autenticación requerida o rechazada", content = @Content(schema = @Schema(description = "El formato depende del manejador de errores"))),
            @ApiResponse(responseCode = "403", description = "Rol insuficiente", content = @Content(schema = @Schema(description = "El formato depende del manejador de errores")))
    })
    @PutMapping("/{itemId}")
    public ProductInOrder modifyItem(@Parameter(description = "Identificador del elemento del carrito.") @PathVariable("itemId") String itemId, @io.swagger.v3.oas.annotations.parameters.RequestBody(description = "Nueva cantidad como entero JSON.", required = true) @RequestBody Integer quantity, @Parameter(hidden = true) Principal principal) {
        User user = userService.findOne(principal.getName());
         productInOrderService.update(itemId, quantity, user);
        return productInOrderService.findOne(itemId, user);
    }

    @Operation(summary = "Eliminar elemento del carrito",
            description = "Requiere rol CUSTOMER. Elimina el elemento indicado del carrito del usuario autenticado.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Operación completada sin cuerpo de respuesta", content = @Content),
            @ApiResponse(responseCode = "401", description = "Autenticación requerida o rechazada", content = @Content(schema = @Schema(description = "El formato depende del manejador de errores"))),
            @ApiResponse(responseCode = "403", description = "Rol insuficiente", content = @Content(schema = @Schema(description = "El formato depende del manejador de errores")))
    })
    @DeleteMapping("/{itemId}")
    public void deleteItem(@Parameter(description = "Identificador del elemento del carrito.") @PathVariable("itemId") String itemId, @Parameter(hidden = true) Principal principal) {
        User user = userService.findOne(principal.getName());
         cartService.delete(itemId, user);
         // flush memory into DB
    }


    @Operation(summary = "Confirmar compra",
            description = "Requiere rol CUSTOMER. Ejecuta el checkout del carrito del usuario autenticado.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Checkout completado sin cuerpo de respuesta", content = @Content),
            @ApiResponse(responseCode = "401", description = "Autenticación requerida o rechazada", content = @Content(schema = @Schema(description = "El formato depende del manejador de errores"))),
            @ApiResponse(responseCode = "403", description = "Rol insuficiente", content = @Content(schema = @Schema(description = "El formato depende del manejador de errores")))
    })
    @PostMapping("/checkout")
    public ResponseEntity checkout(@Parameter(hidden = true) Principal principal) {
        User user = userService.findOne(principal.getName());// Email as username
        cartService.checkout(user);
        return ResponseEntity.ok(null);
    }


}
